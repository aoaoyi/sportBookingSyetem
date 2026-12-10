package com.sportbooking.dao;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import org.hibernate.Session;

import jakarta.persistence.LockModeType;

import com.sportbooking.entity.Booking;
import com.sportbooking.entity.BookingEquipment;
import com.sportbooking.entity.Facility;
import com.sportbooking.entity.TimeSlot;
import com.sportbooking.util.BookingRules;
import com.sportbooking.util.HibernateUtil;

/**
 * Admin side of bookings (member D):
 *  - usage statistics for the Admin Dashboard chart (cancelled bookings are NOT counted)
 *  - list / filter all bookings and change their status (Manage Bookings page)
 */
public class AdminBookingDAO extends AdminBaseDAO {

    /** Every status an admin may choose (which ones are offered depends on the booking, see allowedNext). */
    public static final List<String> ADMIN_STATUSES = List.of(
            BookingRules.PENDING, BookingRules.CONFIRMED, BookingRules.CANCELLED, BookingRules.COMPLETED);

    /**
     * Which statuses the admin may change this booking to (status flow):
     *
     *   Pending   -> Confirmed (payment received, before the session starts), Cancelled
     *   Confirmed -> Cancelled, Completed (only once the session has started)
     *   Cancelled -> Confirmed or Pending (restore, before the session starts and only if the slot is
     *                still free; restoring to Pending gives the user a new 24-hour payment window)
     *   Completed -> nothing (final)
     *
     * The page shows only these options, and changeStatus() checks them again.
     */
    public static List<String> allowedNext(Booking b, LocalDateTime now) {
        boolean started = !startOf(b).isAfter(now);
        List<String> next = new ArrayList<>();
        switch (b.getStatus()) {
            case BookingRules.PENDING:
                if (!started) next.add(BookingRules.CONFIRMED);
                next.add(BookingRules.CANCELLED);
                break;
            case BookingRules.CONFIRMED:
                next.add(BookingRules.CANCELLED);
                if (started) next.add(BookingRules.COMPLETED);
                break;
            case BookingRules.CANCELLED:
                if (!started) {
                    next.add(BookingRules.CONFIRMED);
                    next.add(BookingRules.PENDING);
                }
                break;
            default:
                break;   // Completed: final
        }
        return next;
    }

    /** booking date + start of its first slot */
    private static LocalDateTime startOf(Booking b) {
        java.time.LocalTime first = null;
        for (TimeSlot t : b.getSlots()) {
            if (first == null || t.getStartTime().isBefore(first)) first = t.getStartTime();
        }
        return b.getBookingDate().atTime(first == null ? java.time.LocalTime.MIDNIGHT : first);
    }

    /** At most this many bookings are listed at once (use the filters to narrow down). */
    public static final int MAX_ROWS = 300;

    /** id + name of every facility, ordered by name (used for the chart and the drop-down). */
    public List<Facility> getFacilities() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("from Facility f order by f.name", Facility.class).getResultList();
        }
    }

    /**
     * Number of (not cancelled) bookings per facility per day of the given year.
     *
     * Result: facilityId -> counts[month 0..11][day 0..30]
     * e.g. counts.get(1)[11][24] = bookings of facility 1 on 25 December.
     * Every facility gets an entry, also if it has no bookings (all zeros).
     */
    public Map<Integer, int[][]> getDailyCounts(int year) {
        Map<Integer, int[][]> result = new LinkedHashMap<>();
        for (Facility f : getFacilities()) {
            result.put(f.getFacilityId(), emptyYear(year));
        }

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            List<Object[]> rows = session.createQuery(
                    "select b.facility.facilityId, b.bookingDate, count(b) from Booking b "
                  + "where b.status <> :cancelled and b.bookingDate >= :from and b.bookingDate < :to "
                  + "group by b.facility.facilityId, b.bookingDate",
                    Object[].class)
                .setParameter("cancelled", BookingRules.CANCELLED)
                .setParameter("from", LocalDate.of(year, 1, 1))
                .setParameter("to", LocalDate.of(year + 1, 1, 1))
                .getResultList();

            for (Object[] row : rows) {
                Integer facilityId = (Integer) row[0];
                LocalDate date = (LocalDate) row[1];
                long count = ((Number) row[2]).longValue();
                int[][] counts = result.get(facilityId);
                if (counts != null) {
                    counts[date.getMonthValue() - 1][date.getDayOfMonth() - 1] = (int) count;
                }
            }
        }
        return result;
    }

    /** Years that have bookings, plus the current year, newest first (for the year drop-down). */
    public List<Integer> getYears() {
        TreeSet<Integer> years = new TreeSet<>();
        years.add(LocalDate.now().getYear());
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            List<LocalDate> dates = session.createQuery(
                    "select min(b.bookingDate) from Booking b", LocalDate.class).getResultList();
            List<LocalDate> maxDates = session.createQuery(
                    "select max(b.bookingDate) from Booking b", LocalDate.class).getResultList();
            if (!dates.isEmpty() && dates.get(0) != null && !maxDates.isEmpty() && maxDates.get(0) != null) {
                for (int y = dates.get(0).getYear(); y <= maxDates.get(0).getYear(); y++) {
                    years.add(y);
                }
            }
        }
        return new ArrayList<>(years.descendingSet());
    }

    // ------------------------------------------------------------------
    //  Manage Bookings
    // ------------------------------------------------------------------

    /**
     * Runs the automatic status changes of the booking module first
     * (unpaid -> Cancelled, finished -> Completed), so the admin sees up-to-date statuses.
     */
    public void refreshStatuses() {
        try {
            new BookingDAO().refreshStatuses();
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * All bookings matching the filters (every filter is optional), newest booking date first.
     * The user, facility, slots and equipment are loaded too, so the page can show them.
     *
     * @param search part of the user's name, email or student/staff ID, or a booking number
     */
    public List<Booking> search(Integer facilityId, String status, LocalDate from, LocalDate to, String search) {
        return read(s -> {
            StringBuilder hql = new StringBuilder(
                    "select b from Booking b join fetch b.user u join fetch b.facility f where 1 = 1");
            if (facilityId != null) hql.append(" and f.facilityId = :fid");
            if (status != null)     hql.append(" and b.status = :status");
            if (from != null)       hql.append(" and b.bookingDate >= :from");
            if (to != null)         hql.append(" and b.bookingDate <= :to");
            Integer bookingNo = bookingNumber(search);
            if (search != null) {
                hql.append(" and (lower(u.fullName) like :text or lower(u.email) like :text"
                         + " or lower(u.studentId) like :text"
                         + (bookingNo != null ? " or b.bookingId = :no" : "") + ")");
            }
            hql.append(" order by b.bookingDate desc, b.bookingId desc");

            var query = s.createQuery(hql.toString(), Booking.class);
            if (facilityId != null) query.setParameter("fid", facilityId);
            if (status != null)     query.setParameter("status", status);
            if (from != null)       query.setParameter("from", from);
            if (to != null)         query.setParameter("to", to);
            if (search != null)     query.setParameter("text", "%" + search.toLowerCase() + "%");
            if (bookingNo != null)  query.setParameter("no", bookingNo);
            query.setMaxResults(MAX_ROWS);
            List<Booking> bookings = query.getResultList();

            // load slots and equipment while the Session is still open
            for (Booking b : bookings) {
                for (TimeSlot t : b.getSlots()) {
                    t.getStartTime();
                }
                for (BookingEquipment be : b.getEquipment()) {
                    be.getEquipment().getName();
                }
            }
            return bookings;
        });
    }

    /**
     * Admin changes the status of a booking to Confirmed, Cancelled or Completed.
     *
     * Re-activating a CANCELLED booking could cause a double booking (someone else may have
     * booked the freed slot since), so in that case the slots are checked first, with the
     * facility row locked - the same protection the booking module uses.
     */
    public void changeStatus(int bookingId, String newStatus) {
        if (!ADMIN_STATUSES.contains(newStatus)) {
            throw new UserError("Unknown status.");
        }
        write(s -> {
            Booking b = require(s.find(Booking.class, bookingId, LockModeType.PESSIMISTIC_WRITE), "The booking");
            String old = b.getStatus();
            if (old.equals(newStatus)) {
                throw new UserError("Booking " + reference(bookingId) + " is already " + newStatus + ".");
            }
            if (!allowedNext(b, LocalDateTime.now()).contains(newStatus)) {
                throw new UserError("Booking " + reference(bookingId) + " cannot be changed from "
                        + old + " to " + newStatus + ". " + reason(old, newStatus));
            }

            if (BookingRules.CANCELLED.equals(old)) {
                // lock the facility so nobody books these slots while we check
                s.find(Facility.class, b.getFacility().getFacilityId(), LockModeType.PESSIMISTIC_WRITE);
                List<Integer> slotIds = new ArrayList<>();
                for (TimeSlot t : b.getSlots()) {
                    slotIds.add(t.getSlotId());
                }
                if (!slotIds.isEmpty()) {
                    long taken = s.createQuery(
                            "select count(o) from Booking o join o.slots t where o.bookingId <> :id "
                          + "and o.bookingDate = :date and o.status <> :cancelled and t.slotId in :slots", Long.class)
                        .setParameter("id", bookingId)
                        .setParameter("date", b.getBookingDate())
                        .setParameter("cancelled", BookingRules.CANCELLED)
                        .setParameter("slots", slotIds)
                        .getSingleResult();
                    if (taken > 0) {
                        throw new UserError("Booking " + reference(bookingId) + " cannot be restored: "
                                + "its time slot has been booked by someone else since it was cancelled.");
                    }
                }
            }

            b.setStatus(newStatus);                       // saved at commit
            if (BookingRules.CONFIRMED.equals(newStatus) && b.getPaidAt() == null) {
                b.setPaidAt(LocalDateTime.now());         // confirmed by the admin = treated as paid now
            }
            if (BookingRules.PENDING.equals(newStatus)) {
                // new payment window: the 24 hours are counted from created_at,
                // otherwise the automatic check would cancel it again at once
                b.setCreatedAt(LocalDateTime.now());
                b.setPaidAt(null);
            }
            return null;
        });
    }

    /** Explanation shown when a status change is not allowed. */
    private static String reason(String from, String to) {
        if (BookingRules.COMPLETED.equals(from)) {
            return "A completed booking is final.";
        }
        if (BookingRules.COMPLETED.equals(to)) {
            return "Only a confirmed booking whose session has started can be marked as completed.";
        }
        if (BookingRules.CONFIRMED.equals(to) || BookingRules.PENDING.equals(to)) {
            return "The session has already started, so it can no longer be restored or confirmed.";
        }
        return "This change is not allowed.";
    }

    /** Same booking number format as the booking module, e.g. BK000012. */
    public static String reference(int bookingId) {
        return String.format("BK%06d", bookingId);
    }

    /** "12", "#12" or "BK000012" -> 12; anything else -> null */
    private static Integer bookingNumber(String search) {
        if (search == null) return null;
        String digits = search.trim().toUpperCase().replaceFirst("^(BK|#)", "");
        if (!digits.matches("\\d{1,9}")) return null;
        return Integer.parseInt(digits);
    }

    /** 12 arrays, one per month, each as long as that month (28-31 days). */
    private static int[][] emptyYear(int year) {
        int[][] counts = new int[12][];
        for (int m = 0; m < 12; m++) {
            counts[m] = new int[LocalDate.of(year, m + 1, 1).lengthOfMonth()];
        }
        return counts;
    }
}
