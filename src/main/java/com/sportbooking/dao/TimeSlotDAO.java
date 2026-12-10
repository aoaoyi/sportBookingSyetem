package com.sportbooking.dao;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.hibernate.Session;

import com.sportbooking.entity.Facility;
import com.sportbooking.entity.TimeSlot;

/** Time slots and operating hours of a facility - admin CRUD and "Generate slots". */
public class TimeSlotDAO extends AdminBaseDAO {

    public List<TimeSlot> findByFacility(int facilityId) {
        return read(s -> s.createQuery(
                "from TimeSlot t where t.facility.facilityId = :fid order by t.startTime", TimeSlot.class)
            .setParameter("fid", facilityId)
            .getResultList());
    }

    /** slotId -> number of bookings that contain the slot (for one facility) */
    public Map<Integer, Long> usageCounts(int facilityId) {
        return read(s -> CategoryDAO.toMap(s.createQuery(
                "select t.slotId, count(b) from Booking b join b.slots t "
              + "where t.facility.facilityId = :fid group by t.slotId", Object[].class)
            .setParameter("fid", facilityId)
            .getResultList()));
    }

    public void add(int facilityId, LocalTime start, LocalTime end, String status) {
        write(s -> {
            Facility f = require(s.get(Facility.class, facilityId), "The facility");
            check(s, f, -1, start, end);
            TimeSlot t = new TimeSlot();
            t.setFacility(f);
            t.setStartTime(start);
            t.setEndTime(end);
            t.setStatus(status);
            s.persist(t);
            return null;
        });
    }

    /** A slot that is already in bookings may only be opened/closed, not moved to another time. */
    public void update(int slotId, LocalTime start, LocalTime end, String status) {
        write(s -> {
            TimeSlot t = require(s.get(TimeSlot.class, slotId), "The time slot");
            boolean timeChanged = !t.getStartTime().equals(start) || !t.getEndTime().equals(end);
            if (timeChanged && usage(s, slotId) > 0) {
                throw new UserError("This slot is already used in bookings, so its time cannot be changed. "
                        + "You can close it (unavailable) and add a new slot instead.");
            }
            if (timeChanged) {
                // only a new time needs checking, so a slot outside new opening hours can still be closed
                check(s, t.getFacility(), slotId, start, end);
            }
            t.setStartTime(start);
            t.setEndTime(end);
            t.setStatus(status);
            return null;
        });
    }

    public void delete(int slotId) {
        write(s -> {
            TimeSlot t = require(s.get(TimeSlot.class, slotId), "The time slot");
            long used = usage(s, slotId);
            if (used > 0) {
                throw new UserError("This slot is used in " + used + " booking" + (used == 1 ? "" : "s")
                        + " and cannot be deleted. Close it (unavailable) instead.");
            }
            s.remove(t);
            return null;
        });
    }

    /**
     * "Generate slots": fills the opening hours with slots of the given length,
     * e.g. 08:00-22:00 with 60 minutes = 14 slots. Slots that would overlap an existing
     * slot are skipped, so it can be run again after the opening hours change.
     * Returns how many slots were created.
     */
    public int generate(int facilityId, int minutes) {
        return write(s -> {
            Facility f = require(s.get(Facility.class, facilityId), "The facility");
            int created = 0;
            LocalTime start = f.getOpenTime();
            while (true) {
                LocalTime end = start.plusMinutes(minutes);
                // stop at closing time (and if the time would run past midnight)
                if (end.isAfter(f.getCloseTime()) || !end.isAfter(start)) {
                    break;
                }
                if (overlapping(s, facilityId, -1, start, end) == 0) {
                    TimeSlot t = new TimeSlot();
                    t.setFacility(f);
                    t.setStartTime(start);
                    t.setEndTime(end);
                    t.setStatus(TimeSlot.AVAILABLE);
                    s.persist(t);
                    created++;
                }
                start = end;
            }
            return created;
        });
    }

    /**
     * Changes the operating hours of the facility.
     * Returns how many existing slots are now outside the new hours (the admin is told to close them).
     */
    public long updateHours(int facilityId, LocalTime open, LocalTime close) {
        return write(s -> {
            Facility f = require(s.get(Facility.class, facilityId), "The facility");
            f.setOpenTime(open);
            f.setCloseTime(close);
            return s.createQuery(
                    "select count(t) from TimeSlot t where t.facility.facilityId = :fid "
                  + "and (t.startTime < :open or t.endTime > :close)", Long.class)
                .setParameter("fid", facilityId)
                .setParameter("open", open)
                .setParameter("close", close)
                .getSingleResult();
        });
    }

    /**
     * Parts of the opening hours that no slot covers, e.g. "15:30 - 16:00, 21:00 - 22:00".
     * Gaps are allowed (e.g. a cleaning break) but the admin is told about them.
     * Returns null when there are no slots at all or no gaps.
     */
    public String gapSummary(int facilityId) {
        return read(s -> {
            Facility f = s.get(Facility.class, facilityId);
            if (f == null) {
                return null;
            }
            List<TimeSlot> slots = s.createQuery(
                    "from TimeSlot t where t.facility.facilityId = :fid order by t.startTime", TimeSlot.class)
                .setParameter("fid", facilityId)
                .getResultList();
            if (slots.isEmpty()) {
                return null;
            }
            List<String> parts = new ArrayList<>();
            for (LocalTime[] gap : gaps(f.getOpenTime(), f.getCloseTime(), slots)) {
                parts.add(gap[0] + " - " + gap[1]);
            }
            return parts.isEmpty() ? null : String.join(", ", parts);
        });
    }

    /**
     * Finds the gaps: walk through the slots in time order and remember up to when
     * the day is already covered ("covered"). A slot that starts later than that leaves a gap.
     * Slots must be sorted by start time.
     */
    public static List<LocalTime[]> gaps(LocalTime open, LocalTime close, List<TimeSlot> slots) {
        List<LocalTime[]> gaps = new ArrayList<>();
        LocalTime covered = open;
        for (TimeSlot t : slots) {
            if (t.getStartTime().isAfter(covered) && covered.isBefore(close)) {
                LocalTime gapEnd = t.getStartTime().isBefore(close) ? t.getStartTime() : close;
                gaps.add(new LocalTime[] { covered, gapEnd });
            }
            if (t.getEndTime().isAfter(covered)) {
                covered = t.getEndTime();
            }
        }
        if (covered.isBefore(close)) {
            gaps.add(new LocalTime[] { covered, close });
        }
        return gaps;
    }

    // ------------------------------------------------------------------

    /** Slot must be inside the opening hours and must not overlap another slot of the facility. */
    private static void check(Session s, Facility f, int exceptSlotId, LocalTime start, LocalTime end) {
        if (start.isBefore(f.getOpenTime()) || end.isAfter(f.getCloseTime())) {
            throw new UserError("The slot must be within the opening hours of " + f.getName()
                    + " (" + f.getOpenTime() + " - " + f.getCloseTime() + ").");
        }
        if (overlapping(s, f.getFacilityId(), exceptSlotId, start, end) > 0) {
            throw new UserError("The slot " + start + " - " + end + " overlaps another slot of " + f.getName() + ".");
        }
    }

    /** Two slots overlap when one starts before the other ends and ends after the other starts. */
    private static long overlapping(Session s, int facilityId, int exceptSlotId, LocalTime start, LocalTime end) {
        return s.createQuery(
                "select count(t) from TimeSlot t where t.facility.facilityId = :fid and t.slotId <> :id "
              + "and t.startTime < :end and t.endTime > :start", Long.class)
            .setParameter("fid", facilityId)
            .setParameter("id", exceptSlotId)
            .setParameter("start", start)
            .setParameter("end", end)
            .getSingleResult();
    }

    private static long usage(Session s, int slotId) {
        return s.createQuery(
                "select count(b) from Booking b join b.slots t where t.slotId = :id", Long.class)
            .setParameter("id", slotId)
            .getSingleResult();
    }
}
