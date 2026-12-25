package com.sportbooking.dao;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.hibernate.Session;
import org.hibernate.Transaction;
import org.hibernate.exception.ConstraintViolationException;

import com.sportbooking.entity.BookingEquipment;
import com.sportbooking.entity.User;
import com.sportbooking.model.BookedEquipment;
import com.sportbooking.model.Booking;
import com.sportbooking.model.Equipment;
import com.sportbooking.model.Facility;
import com.sportbooking.model.TimeSlot;
import com.sportbooking.util.BookingRules;
import com.sportbooking.util.HibernateUtil;

import jakarta.persistence.LockModeType;

/**
 * All database work for booking: availability, creating, paying, cancelling, My Bookings.
 *
 * Uses Hibernate (JPA) instead of plain JDBC: the tables are mapped by the classes in
 * com.sportbooking.entity, and queries are written in HQL (Hibernate Query Language),
 * which uses class and field names instead of table and column names.
 *
 * The servlets and JSPs still receive the simple model classes (com.sportbooking.model),
 * so nothing outside this class had to change. The public methods are the same as before.
 *
 * Status rules are in BookingRules. Before any read or write, refreshStatuses()
 * cancels unpaid bookings whose payment deadline has passed and marks finished
 * Confirmed bookings as Completed, so the data is always up to date.
 */
public class BookingDAO {

    // ------------------------------------------------------------------
    //  Transaction helper
    // ------------------------------------------------------------------

    /** A piece of work that runs inside one Hibernate transaction. */
    @FunctionalInterface
    private interface Work<T> {
        T run(Session session) throws BookingException;
    }

    /**
     * Opens a Session, runs the work in a transaction and commits it.
     * On any error the transaction is rolled back, so nothing half-done is saved.
     * Hibernate errors are passed on as SQLException, which the servlets already handle.
     */
    private <T> T inTransaction(Work<T> work) throws BookingException, SQLException {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                T result = work.run(session);
                session.flush();
                tx.commit();
                return result;
            } catch (BookingException e) {
                rollback(tx);
                throw e;
            } catch (RuntimeException e) {
                rollback(tx);
                if (isConstraintViolation(e)) {
                    throw new BookingException("Sorry, one of the selected slots has just been booked. Please try again.");
                }
                throw new SQLException("Database error: " + e.getMessage(), e);
            }
        }
    }

    /** Same as inTransaction, for reads that cannot raise a BookingException. */
    private <T> T read(Work<T> work) throws SQLException {
        try {
            return inTransaction(work);
        } catch (BookingException e) {
            throw new SQLException(e.getMessage(), e);   // not expected for reads
        }
    }

    private static void rollback(Transaction tx) {
        if (tx != null && tx.isActive()) {
            tx.rollback();
        }
    }

    private static boolean isConstraintViolation(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof ConstraintViolationException || t instanceof SQLIntegrityConstraintViolationException) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------
    //  Automatic status changes
    // ------------------------------------------------------------------

    /**
     * 1. Pending  -> Cancelled  when not paid within PAYMENT_WINDOW_HOURS, or the session has started.
     *    The slot becomes free for other users again.
     * 2. Confirmed -> Completed when the last booked slot has ended.
     * Called at the start of every booking operation and every minute by BookingStatusScheduler.
     * Member D (admin dashboard) can also call it before listing all bookings.
     */
    public void refreshStatuses() throws SQLException {
        read(session -> {
            refreshStatuses(session);
            return null;
        });
    }

    private void refreshStatuses(Session session) {
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();

        // Pending: only bookings made more than 24 h ago, or for today or earlier, can have expired
        List<com.sportbooking.entity.Booking> pending = session.createQuery(
                "select distinct b from Booking b left join fetch b.slots "
              + "where b.status = :pending and (b.createdAt <= :limit or b.bookingDate <= :today)",
                com.sportbooking.entity.Booking.class)
            .setParameter("pending", BookingRules.PENDING)
            .setParameter("limit", now.minusHours(BookingRules.PAYMENT_WINDOW_HOURS))
            .setParameter("today", today)
            .getResultList();
        for (com.sportbooking.entity.Booking b : pending) {
            if (!b.getCreatedAt().isAfter(now.minusHours(BookingRules.PAYMENT_WINDOW_HOURS))
                    || !startOf(b).isAfter(now)) {
                b.setStatus(BookingRules.CANCELLED);          // saved automatically at commit
            }
        }

        // Confirmed: only bookings for today or earlier can have finished
        List<com.sportbooking.entity.Booking> confirmed = session.createQuery(
                "select distinct b from Booking b left join fetch b.slots "
              + "where b.status = :confirmed and b.bookingDate <= :today",
                com.sportbooking.entity.Booking.class)
            .setParameter("confirmed", BookingRules.CONFIRMED)
            .setParameter("today", today)
            .getResultList();
        for (com.sportbooking.entity.Booking b : confirmed) {
            if (!endOf(b).isAfter(now)) {
                b.setStatus(BookingRules.COMPLETED);
            }
        }
    }

    /** booking_date + start of the first slot */
    private static LocalDateTime startOf(com.sportbooking.entity.Booking b) {
        LocalTime first = b.getSlots().stream().map(s -> s.getStartTime())
                .min(LocalTime::compareTo).orElse(LocalTime.MIDNIGHT);
        return b.getBookingDate().atTime(first);
    }

    /**
     * True if the slot lies fully inside the facility's operating hours.
     * A close time (or slot end) of 00:00 means midnight at the end of the day.
     */
    private static boolean withinOperatingHours(com.sportbooking.entity.Facility f,
                                                LocalTime start, LocalTime end) {
        LocalTime open = f.getOpenTime();
        LocalTime close = f.getCloseTime();
        if (open == null || close == null || start == null || end == null) {
            return true; // no hours recorded: nothing to check against
        }
        int openMin = open.toSecondOfDay() / 60;
        int closeMin = close.equals(LocalTime.MIDNIGHT) ? 24 * 60 : close.toSecondOfDay() / 60;
        int startMin = start.toSecondOfDay() / 60;
        int endMin = end.equals(LocalTime.MIDNIGHT) ? 24 * 60 : end.toSecondOfDay() / 60;
        return startMin >= openMin && endMin <= closeMin && startMin < endMin;
    }

    /** booking_date + end of the last slot */
    private static LocalDateTime endOf(com.sportbooking.entity.Booking b) {
        LocalTime last = b.getSlots().stream().map(s -> s.getEndTime())
                .max(LocalTime::compareTo).orElse(LocalTime.MIDNIGHT);
        return b.getBookingDate().atTime(last);
    }

    // ------------------------------------------------------------------
    //  Reading data for the page
    // ------------------------------------------------------------------

    public List<Facility> getAllFacilities() throws SQLException {
        return read(session -> {
            List<Facility> list = new ArrayList<>();
            for (com.sportbooking.entity.Facility f : session.createQuery(
                    "from Facility f order by f.category.categoryId, f.name",
                    com.sportbooking.entity.Facility.class).getResultList()) {
                list.add(toModel(f));
            }
            return list;
        });
    }

    public Facility getFacility(int facilityId) throws SQLException {
        return read(session -> {
            com.sportbooking.entity.Facility f = session.get(com.sportbooking.entity.Facility.class, facilityId);
            return f == null ? null : toModel(f);
        });
    }

    /**
     * All slots of a facility, each marked booked / past for the given date.
     * This is what the timetable grid shows.
     */
    public List<TimeSlot> getSlotsWithAvailability(int facilityId, LocalDate date) throws SQLException {
        return read(session -> {
            refreshStatuses(session);

            // slot ids already held by a booking that is not cancelled on that date
            Set<Integer> booked = new HashSet<>(session.createQuery(
                    "select s.slotId from Booking b join b.slots s "
                  + "where b.facility.facilityId = :fid and b.bookingDate = :date and b.status <> :cancelled",
                    Integer.class)
                .setParameter("fid", facilityId)
                .setParameter("date", date)
                .setParameter("cancelled", BookingRules.CANCELLED)
                .getResultList());

            com.sportbooking.entity.Facility facility = session.get(com.sportbooking.entity.Facility.class, facilityId);

            List<TimeSlot> list = new ArrayList<>();
            for (com.sportbooking.entity.TimeSlot ts : session.createQuery(
                    "from TimeSlot t where t.facility.facilityId = :fid order by t.startTime",
                    com.sportbooking.entity.TimeSlot.class)
                    .setParameter("fid", facilityId)
                    .getResultList()) {
                TimeSlot slot = toModel(ts, facilityId);
                slot.setBooked(booked.contains(ts.getSlotId()));
                slot.setPast(isPast(date, slot.getStartTime()));
                // slots outside the facility's operating hours are shown as closed
                if (facility != null && !withinOperatingHours(facility, ts.getStartTime(), ts.getEndTime())) {
                    slot.setStatus(com.sportbooking.entity.TimeSlot.UNAVAILABLE);
                }
                list.add(slot);
            }
            return list;
        });
    }

    /** Equipment that can be rented with this facility (same category, currently available). */
    public List<Equipment> getEquipmentForFacility(int facilityId) throws SQLException {
        return read(session -> {
            List<Equipment> list = new ArrayList<>();
            for (com.sportbooking.entity.Equipment e : availableEquipment(session, facilityId, null)) {
                list.add(toModel(e));
            }
            return list;
        });
    }

    /** Available equipment of the facility's category; only the given ids if ids is not null. */
    private static List<com.sportbooking.entity.Equipment> availableEquipment(Session session, int facilityId,
                                                                            List<Integer> ids) {
        String hql = "select e from Equipment e, Facility f "
                   + "where f.facilityId = :fid and e.category = f.category and e.status = :available"
                   + (ids == null ? "" : " and e.equipmentId in :ids")
                   + " order by e.name";
        var query = session.createQuery(hql, com.sportbooking.entity.Equipment.class)
                .setParameter("fid", facilityId)
                .setParameter("available", com.sportbooking.entity.Equipment.AVAILABLE);
        if (ids != null) {
            query.setParameter("ids", ids);
        }
        return query.getResultList();
    }

    // ------------------------------------------------------------------
    //  Creating a booking (double-booking prevention happens here)
    // ------------------------------------------------------------------

    /**
     * Creates a Pending booking inside ONE transaction and returns its booking_id.
     * The slots are held for the user until the payment deadline.
     *
     * How double booking is prevented:
     *  1. The facility row is locked (LockModeType.PESSIMISTIC_WRITE = SELECT ... FOR UPDATE).
     *     A second user booking the same facility at the same moment has to wait
     *     at this line until the first transaction commits or rolls back.
     *  2. With the lock held, we check whether any chosen slot is already in a
     *     non-cancelled booking for that date. If so, nothing is saved.
     *  3. Only then is the Booking saved (Hibernate also inserts its booking_slots and
     *     booking_equipment rows), and everything is committed together (or rolled back together).
     *
     * The fee is always calculated here from database prices,
     * never taken from the browser.
     */
    public int createBooking(int userId, int facilityId, LocalDate date,
                             List<Integer> slotIds, Map<Integer, Integer> equipmentQty)
            throws BookingException, SQLException {

        if (slotIds == null || slotIds.isEmpty()) {
            throw new BookingException("Please select at least one time slot.");
        }

        // expired unpaid bookings release their slots first
        refreshStatuses();

        return inTransaction(session -> {
            // 1. lock the facility row
            com.sportbooking.entity.Facility facility = session.find(
                    com.sportbooking.entity.Facility.class, facilityId, LockModeType.PESSIMISTIC_WRITE);
            if (facility == null) {
                throw new BookingException("The selected facility does not exist.");
            }
            if (!facility.isAvailable()) {
                throw new BookingException(facility.getName()
                        + " is currently unavailable (e.g. under maintenance). Please choose another facility.");
            }

            User user = session.get(User.class, userId);
            if (user == null) {
                throw new BookingException("Your account could not be found. Please log in again.");
            }

            // 2a. the chosen slots must belong to this facility and be open
            List<com.sportbooking.entity.TimeSlot> slots = session.createQuery(
                    "from TimeSlot t where t.facility.facilityId = :fid and t.slotId in :ids order by t.startTime",
                    com.sportbooking.entity.TimeSlot.class)
                .setParameter("fid", facilityId)
                .setParameter("ids", slotIds)
                .getResultList();
            if (slots.size() != new HashSet<>(slotIds).size()) {
                throw new BookingException("One of the selected time slots is not valid for this facility.");
            }
            for (com.sportbooking.entity.TimeSlot s : slots) {
                TimeSlot m = toModel(s, facilityId);
                if (!com.sportbooking.entity.TimeSlot.AVAILABLE.equals(s.getStatus())) {
                    throw new BookingException("The slot " + m.getLabel() + " is closed and cannot be booked.");
                }
                if (isPast(date, s.getStartTime())) {
                    throw new BookingException("The slot " + m.getLabel() + " has already started or passed.");
                }
                if (!withinOperatingHours(facility, s.getStartTime(), s.getEndTime())) {
                    throw new BookingException("The slot " + m.getLabel() + " is outside the operating hours of "
                            + facility.getName() + " (" + facility.getOpenTime() + " - " + facility.getCloseTime() + ").");
                }
            }

            // 2b. none of them may be taken already
            List<com.sportbooking.entity.TimeSlot> takenSlots = session.createQuery(
                    "select distinct s from Booking b join b.slots s "
                  + "where b.bookingDate = :date and b.status <> :cancelled and s.slotId in :ids "
                  + "order by s.startTime",
                    com.sportbooking.entity.TimeSlot.class)
                .setParameter("date", date)
                .setParameter("cancelled", BookingRules.CANCELLED)
                .setParameter("ids", slotIds)
                .getResultList();
            if (!takenSlots.isEmpty()) {
                List<String> taken = new ArrayList<>();
                for (com.sportbooking.entity.TimeSlot s : takenSlots) {
                    taken.add(toModel(s, facilityId).getLabel());
                }
                throw new BookingException("Sorry, " + String.join(", ", taken)
                        + " on " + date + " has just been booked by someone else. Please choose another slot.");
            }

            // 2c. equipment must exist, be available and match the facility
            List<com.sportbooking.entity.Equipment> rented = Collections.emptyList();
            if (equipmentQty != null && !equipmentQty.isEmpty()) {
                List<Integer> ids = new ArrayList<>(equipmentQty.keySet());
                rented = availableEquipment(session, facilityId, ids);
                if (rented.size() != ids.size()) {
                    throw new BookingException("One of the selected equipment items is no longer available for this facility.");
                }
            }

            // 3. work out the total fee from database prices
            BigDecimal total = BigDecimal.ZERO;
            for (com.sportbooking.entity.TimeSlot s : slots) {
                total = total.add(facility.getRatePerHour().multiply(toModel(s, facilityId).getHours()));
            }
            for (com.sportbooking.entity.Equipment e : rented) {
                total = total.add(e.getUnitFee().multiply(BigDecimal.valueOf(equipmentQty.get(e.getEquipmentId()))));
            }
            total = total.setScale(2, RoundingMode.HALF_UP);

            // 4. save everything: one persist() writes bookings, booking_slots and booking_equipment
            com.sportbooking.entity.Booking booking = new com.sportbooking.entity.Booking();
            booking.setUser(user);
            booking.setFacility(facility);
            booking.setBookingDate(date);
            booking.setTotalFee(total);
            booking.setStatus(BookingRules.PENDING);
            booking.setCreatedAt(LocalDateTime.now());
            booking.getSlots().addAll(slots);
            for (com.sportbooking.entity.Equipment e : rented) {
                booking.addEquipment(e, equipmentQty.get(e.getEquipmentId()));
            }
            session.persist(booking);
            session.flush();
            return booking.getBookingId();
        });
    }

    // ------------------------------------------------------------------
    //  Reading bookings back (details page, My Bookings)
    // ------------------------------------------------------------------

    /** Returns the booking only if it belongs to this user, otherwise null. */
    public Booking getBookingForUser(int bookingId, int userId) throws SQLException {
        return read(session -> {
            refreshStatuses(session);
            List<com.sportbooking.entity.Booking> found = session.createQuery(
                    "select b from Booking b join fetch b.facility "
                  + "where b.bookingId = :id and b.user.accountId = :uid",
                    com.sportbooking.entity.Booking.class)
                .setParameter("id", bookingId)
                .setParameter("uid", userId)
                .getResultList();
            return found.isEmpty() ? null : toModel(found.get(0), userId);
        });
    }

    /** All bookings of one user, newest booking date first. */
    public List<Booking> getBookingsForUser(int userId) throws SQLException {
        return read(session -> {
            refreshStatuses(session);
            List<Booking> list = new ArrayList<>();
            for (com.sportbooking.entity.Booking b : session.createQuery(
                    "select b from Booking b join fetch b.facility "
                  + "where b.user.accountId = :uid order by b.bookingDate desc, b.bookingId desc",
                    com.sportbooking.entity.Booking.class)
                    .setParameter("uid", userId)
                    .getResultList()) {
                list.add(toModel(b, userId));
            }
            return list;
        });
    }

    // ------------------------------------------------------------------
    //  Paying and cancelling
    // ------------------------------------------------------------------

    /**
     * Simulated payment: Pending -> Confirmed.
     * Refused if the booking is not the user's, is no longer Pending, or the payment deadline has passed.
     */
    public void markPaid(int bookingId, int userId) throws BookingException, SQLException {
        refreshStatuses();
        inTransaction(session -> {
            com.sportbooking.entity.Booking entity = lockBooking(session, bookingId, userId);
            if (entity == null) {
                throw new BookingException("Booking not found.");
            }
            Booking b = toModel(entity, userId);
            if (!b.isPending()) {
                throw new BookingException(BookingRules.CANCELLED.equals(b.getStatus())
                        ? "This booking was cancelled because it was not paid in time. The slot may have been taken; please make a new booking."
                        : "This booking has already been paid.");
            }
            if (!b.canPay(LocalDateTime.now())) {
                throw new BookingException("The payment deadline for this booking has passed.");
            }
            entity.setStatus(BookingRules.CONFIRMED);       // Hibernate writes the UPDATE at commit
            entity.setPaidAt(LocalDateTime.now());
            return null;
        });
    }

    /**
     * User cancels a booking: status -> Cancelled, the slots become free, the record stays in history.
     * Pending: allowed until the session starts. Confirmed: allowed until CANCEL_DEADLINE_HOURS before it starts.
     */
    public void cancelBooking(int bookingId, int userId) throws BookingException, SQLException {
        refreshStatuses();
        inTransaction(session -> {
            com.sportbooking.entity.Booking entity = lockBooking(session, bookingId, userId);
            if (entity == null) {
                throw new BookingException("Booking not found.");
            }
            Booking b = toModel(entity, userId);
            if (!b.isPending() && !b.isConfirmed()) {
                throw new BookingException("Only upcoming bookings can be cancelled. This booking is "
                        + b.getStatusLabel().toLowerCase() + ".");
            }
            if (!b.canCancel(LocalDateTime.now())) {
                throw new BookingException("Paid bookings can only be cancelled up to "
                        + BookingRules.CANCEL_DEADLINE_HOURS + " hours before they start.");
            }
            entity.setStatus(BookingRules.CANCELLED);
            return null;
        });
    }

    /** Reads one booking and locks its row (SELECT ... FOR UPDATE) until the transaction ends. */
    private static com.sportbooking.entity.Booking lockBooking(Session session, int bookingId, int userId) {
        com.sportbooking.entity.Booking b = session.find(
                com.sportbooking.entity.Booking.class, bookingId, LockModeType.PESSIMISTIC_WRITE);
        if (b == null || b.getUser().getAccountId() != userId) {
            return null;
        }
        return b;
    }

    // ------------------------------------------------------------------
    //  Entity (database) -> model (what the JSP pages show)
    // ------------------------------------------------------------------

    private static Facility toModel(com.sportbooking.entity.Facility e) {
        Facility f = new Facility();
        f.setFacilityId(e.getFacilityId());
        f.setCategoryId(e.getCategory().getCategoryId());
        f.setName(e.getName());
        f.setLocation(e.getLocation());
        f.setCapacity(e.getCapacity());
        f.setRatePerHour(e.getRatePerHour());
        f.setStatus(e.getStatus());
        f.setOpenTime(e.getOpenTime());
        f.setCloseTime(e.getCloseTime());
        return f;
    }

    private static TimeSlot toModel(com.sportbooking.entity.TimeSlot e, int facilityId) {
        TimeSlot s = new TimeSlot();
        s.setSlotId(e.getSlotId());
        s.setFacilityId(facilityId);
        s.setStartTime(e.getStartTime());
        s.setEndTime(e.getEndTime());
        s.setStatus(e.getStatus());
        return s;
    }

    private static Equipment toModel(com.sportbooking.entity.Equipment e) {
        Equipment m = new Equipment();
        m.setEquipmentId(e.getEquipmentId());
        m.setCategoryId(e.getCategory() == null ? 0 : e.getCategory().getCategoryId());
        m.setName(e.getName());
        m.setUnitFee(e.getUnitFee());
        m.setStatus(e.getStatus());
        m.setDescription(e.getDescription());
        return m;
    }

    /** Copies a booking with its slots (by start time) and rented equipment (by name). */
    private static Booking toModel(com.sportbooking.entity.Booking e, int userId) {
        Booking b = new Booking();
        int facilityId = e.getFacility().getFacilityId();
        b.setBookingId(e.getBookingId());
        b.setUserId(userId);
        b.setFacilityId(facilityId);
        b.setFacilityName(e.getFacility().getName());
        b.setFacilityLocation(e.getFacility().getLocation());
        b.setBookingDate(e.getBookingDate());
        b.setTotalFee(e.getTotalFee());
        b.setStatus(e.getStatus());
        b.setCreatedAt(e.getCreatedAt());
        b.setPaidAt(e.getPaidAt());

        List<com.sportbooking.entity.TimeSlot> slots = new ArrayList<>(e.getSlots());
        slots.sort((x, y) -> x.getStartTime().compareTo(y.getStartTime()));
        for (com.sportbooking.entity.TimeSlot s : slots) {
            b.getSlots().add(toModel(s, facilityId));
        }

        List<BookingEquipment> items = new ArrayList<>(e.getEquipment());
        items.sort((x, y) -> x.getEquipment().getName().compareTo(y.getEquipment().getName()));
        for (BookingEquipment item : items) {
            BookedEquipment be = new BookedEquipment();
            be.setEquipmentId(item.getEquipment().getEquipmentId());
            be.setName(item.getEquipment().getName());
            be.setUnitFee(item.getEquipment().getUnitFee());
            be.setQuantity(item.getQuantity());
            b.getEquipment().add(be);
        }
        return b;
    }

    // ------------------------------------------------------------------
    //  Small utilities
    // ------------------------------------------------------------------

    /** True if the slot on that date starts now or earlier. */
    static boolean isPast(LocalDate date, LocalTime start) {
        LocalDate today = LocalDate.now();
        return date.isBefore(today) || (date.equals(today) && !start.isAfter(LocalTime.now()));
    }
}
