package com.sportbooking.dao;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

import com.sportbooking.model.BookedEquipment;
import com.sportbooking.model.Booking;
import com.sportbooking.model.Equipment;
import com.sportbooking.model.Facility;
import com.sportbooking.model.TimeSlot;
import com.sportbooking.util.BookingRules;
import com.sportbooking.util.DBUtil;

/**
 * All database work for booking: availability, creating, paying, cancelling, My Bookings.
 *
 * Tables used: facilities, time_slots, equipment,
 *              bookings (... status, created_at, paid_at),
 *              booking_slots (booking_id, slot_id),
 *              booking_equipment (booking_id, equipment_id, quantity).
 *
 * Status rules are in BookingRules. Before any read or write, refreshStatuses()
 * cancels unpaid bookings whose payment deadline has passed and marks finished
 * Confirmed bookings as Completed, so the data is always up to date.
 */
public class BookingDAO {

    /**
     * A slot is taken if it belongs to a booking on that date that is not cancelled
     * (Pending, Confirmed or Completed). Expired Pending bookings are cancelled by
     * refreshStatuses() first, so they no longer count.
     */
    private static final String ACTIVE_BOOKING = "b.status <> 'Cancelled'";

    /** Start / end of a booking = booking_date + first slot start / last slot end. */
    private static final String BOOKING_START =
            "TIMESTAMP(b.booking_date, (SELECT MIN(t.start_time) FROM booking_slots x "
          + "JOIN time_slots t ON t.slot_id = x.slot_id WHERE x.booking_id = b.booking_id))";
    private static final String BOOKING_END =
            "TIMESTAMP(b.booking_date, (SELECT MAX(t.end_time) FROM booking_slots x "
          + "JOIN time_slots t ON t.slot_id = x.slot_id WHERE x.booking_id = b.booking_id))";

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
        try (Connection conn = DBUtil.getConnection()) {
            refreshStatuses(conn);
        }
    }

    private void refreshStatuses(Connection conn) throws SQLException {
        Timestamp now = Timestamp.valueOf(LocalDateTime.now());
        String expire = "UPDATE bookings b SET b.status = 'Cancelled' "
                      + "WHERE b.status = 'Pending' "
                      + "AND (b.created_at <= ? OR " + BOOKING_START + " <= ?)";
        try (PreparedStatement ps = conn.prepareStatement(expire)) {
            ps.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now().minusHours(BookingRules.PAYMENT_WINDOW_HOURS)));
            ps.setTimestamp(2, now);
            ps.executeUpdate();
        }
        String complete = "UPDATE bookings b SET b.status = 'Completed' "
                        + "WHERE b.status = 'Confirmed' AND " + BOOKING_END + " <= ?";
        try (PreparedStatement ps = conn.prepareStatement(complete)) {
            ps.setTimestamp(1, now);
            ps.executeUpdate();
        }
    }

    // ------------------------------------------------------------------
    //  Reading data for the page
    // ------------------------------------------------------------------

    public List<Facility> getAllFacilities() throws SQLException {
        String sql = "SELECT facility_id, category_id, name, location, capacity, rate_per_hour, "
                   + "status, open_time, close_time FROM facilities ORDER BY category_id, name";
        List<Facility> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapFacility(rs));
            }
        }
        return list;
    }

    public Facility getFacility(int facilityId) throws SQLException {
        String sql = "SELECT facility_id, category_id, name, location, capacity, rate_per_hour, "
                   + "status, open_time, close_time FROM facilities WHERE facility_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, facilityId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapFacility(rs) : null;
            }
        }
    }

    /**
     * All slots of a facility, each marked booked / past for the given date.
     * This is what the timetable grid shows.
     */
    public List<TimeSlot> getSlotsWithAvailability(int facilityId, LocalDate date) throws SQLException {
        String sql = "SELECT ts.slot_id, ts.facility_id, ts.start_time, ts.end_time, ts.status, "
                   + "  EXISTS (SELECT 1 FROM booking_slots bs "
                   + "          JOIN bookings b ON b.booking_id = bs.booking_id "
                   + "          WHERE bs.slot_id = ts.slot_id AND b.booking_date = ? AND " + ACTIVE_BOOKING
                   + "  ) AS booked "
                   + "FROM time_slots ts WHERE ts.facility_id = ? ORDER BY ts.start_time";
        List<TimeSlot> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection()) {
            refreshStatuses(conn);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(date));
            ps.setInt(2, facilityId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    TimeSlot slot = mapSlot(rs);
                    slot.setBooked(rs.getBoolean("booked"));
                    slot.setPast(isPast(date, slot.getStartTime()));
                    list.add(slot);
                }
            }
            }
        }
        return list;
    }

    /** Equipment that can be rented with this facility (same category, currently available). */
    public List<Equipment> getEquipmentForFacility(int facilityId) throws SQLException {
        String sql = "SELECT e.equipment_id, e.category_id, e.name, e.unit_fee, e.status, e.description "
                   + "FROM equipment e JOIN facilities f ON e.category_id = f.category_id "
                   + "WHERE f.facility_id = ? AND e.status = 'available' ORDER BY e.name";
        List<Equipment> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, facilityId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Equipment e = new Equipment();
                    e.setEquipmentId(rs.getInt("equipment_id"));
                    e.setCategoryId(rs.getInt("category_id"));
                    e.setName(rs.getString("name"));
                    e.setUnitFee(rs.getBigDecimal("unit_fee"));
                    e.setStatus(rs.getString("status"));
                    e.setDescription(rs.getString("description"));
                    list.add(e);
                }
            }
        }
        return list;
    }

    // ------------------------------------------------------------------
    //  Creating a booking (double-booking prevention happens here)
    // ------------------------------------------------------------------

    /**
     * Creates a Pending booking inside ONE transaction and returns its booking_id.
     * The slots are held for the user until the payment deadline.
     *
     * How double booking is prevented:
     *  1. The facility row is locked with SELECT ... FOR UPDATE.
     *     A second user booking the same facility at the same moment has to wait
     *     at this line until the first transaction commits or rolls back.
     *  2. With the lock held, we check whether any chosen slot is already in a
     *     non-cancelled booking for that date. If so, nothing is saved.
     *  3. Only then are bookings, booking_slots and booking_equipment inserted,
     *     and everything is committed together (or rolled back together).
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

        try (Connection conn = DBUtil.getConnection()) {
            refreshStatuses(conn);   // expired unpaid bookings release their slots first
            conn.setAutoCommit(false);
            conn.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            try {
                // 1. lock the facility row
                Facility facility = lockFacility(conn, facilityId);
                if (facility == null) {
                    throw new BookingException("The selected facility does not exist.");
                }
                if (!facility.isAvailable()) {
                    throw new BookingException(facility.getName()
                            + " is currently unavailable (e.g. under maintenance). Please choose another facility.");
                }

                // 2a. the chosen slots must belong to this facility and be open
                List<TimeSlot> slots = loadSlots(conn, facilityId, slotIds);
                if (slots.size() != slotIds.size()) {
                    throw new BookingException("One of the selected time slots is not valid for this facility.");
                }
                for (TimeSlot s : slots) {
                    if (!"available".equals(s.getStatus())) {
                        throw new BookingException("The slot " + s.getLabel() + " is closed and cannot be booked.");
                    }
                    if (isPast(date, s.getStartTime())) {
                        throw new BookingException("The slot " + s.getLabel() + " has already started or passed.");
                    }
                }

                // 2b. none of them may be taken already
                List<String> taken = findTakenSlots(conn, date, slotIds);
                if (!taken.isEmpty()) {
                    throw new BookingException("Sorry, " + String.join(", ", taken)
                            + " on " + date + " has just been booked by someone else. Please choose another slot.");
                }

                // 2c. equipment must exist, be available and match the facility
                List<BookedEquipment> rented = loadEquipment(conn, facilityId, equipmentQty);

                // 3. work out the total fee from database prices
                BigDecimal total = BigDecimal.ZERO;
                for (TimeSlot s : slots) {
                    total = total.add(facility.getRatePerHour().multiply(s.getHours()));
                }
                for (BookedEquipment be : rented) {
                    total = total.add(be.getSubtotal());
                }
                total = total.setScale(2, RoundingMode.HALF_UP);

                // 4. save everything
                int bookingId = insertBooking(conn, userId, facilityId, date, total);
                insertBookingSlots(conn, bookingId, slotIds);
                insertBookingEquipment(conn, bookingId, rented);

                conn.commit();
                return bookingId;

            } catch (BookingException e) {
                conn.rollback();
                throw e;
            } catch (SQLIntegrityConstraintViolationException e) {
                // a UNIQUE constraint on booking_slots (if the database has one) also lands here
                conn.rollback();
                throw new BookingException("Sorry, one of the selected slots has just been booked. Please try again.");
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    // ------------------------------------------------------------------
    //  Reading bookings back (details page, My Bookings)
    // ------------------------------------------------------------------

    private static final String BOOKING_SELECT =
            "SELECT b.booking_id, b.user_id, b.facility_id, b.booking_date, b.total_fee, b.status, "
          + "b.created_at, b.paid_at, f.name AS facility_name, f.location "
          + "FROM bookings b JOIN facilities f ON f.facility_id = b.facility_id ";

    /** Returns the booking only if it belongs to this user, otherwise null. */
    public Booking getBookingForUser(int bookingId, int userId) throws SQLException {
        try (Connection conn = DBUtil.getConnection()) {
            refreshStatuses(conn);
            return loadBooking(conn, bookingId, userId);
        }
    }

    /** All bookings of one user, newest booking date first. */
    public List<Booking> getBookingsForUser(int userId) throws SQLException {
        List<Booking> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection()) {
            refreshStatuses(conn);
            String sql = BOOKING_SELECT + "WHERE b.user_id = ? ORDER BY b.booking_date DESC, b.booking_id DESC";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapBooking(rs));
                    }
                }
            }
            for (Booking b : list) {
                loadDetails(conn, b);
            }
        }
        return list;
    }

    // ------------------------------------------------------------------
    //  Paying and cancelling
    // ------------------------------------------------------------------

    /**
     * Simulated payment: Pending -> Confirmed.
     * Refused if the booking is not the user's, is no longer Pending, or the payment deadline has passed.
     */
    public void markPaid(int bookingId, int userId) throws BookingException, SQLException {
        try (Connection conn = DBUtil.getConnection()) {
            refreshStatuses(conn);
            conn.setAutoCommit(false);
            try {
                Booking b = lockBooking(conn, bookingId, userId);
                if (b == null) {
                    throw new BookingException("Booking not found.");
                }
                if (!b.isPending()) {
                    throw new BookingException(BookingRules.CANCELLED.equals(b.getStatus())
                            ? "This booking was cancelled because it was not paid in time. The slot may have been taken; please make a new booking."
                            : "This booking has already been paid.");
                }
                if (!b.canPay(LocalDateTime.now())) {
                    throw new BookingException("The payment deadline for this booking has passed.");
                }
                String sql = "UPDATE bookings SET status = 'Confirmed', paid_at = ? WHERE booking_id = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
                    ps.setInt(2, bookingId);
                    ps.executeUpdate();
                }
                conn.commit();
            } catch (BookingException | SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    /**
     * User cancels a booking: status -> Cancelled, the slots become free, the record stays in history.
     * Pending: allowed until the session starts. Confirmed: allowed until CANCEL_DEADLINE_HOURS before it starts.
     */
    public void cancelBooking(int bookingId, int userId) throws BookingException, SQLException {
        try (Connection conn = DBUtil.getConnection()) {
            refreshStatuses(conn);
            conn.setAutoCommit(false);
            try {
                Booking b = lockBooking(conn, bookingId, userId);
                if (b == null) {
                    throw new BookingException("Booking not found.");
                }
                if (!b.isPending() && !b.isConfirmed()) {
                    throw new BookingException("Only upcoming bookings can be cancelled. This booking is "
                            + b.getStatusLabel().toLowerCase() + ".");
                }
                if (!b.canCancel(LocalDateTime.now())) {
                    throw new BookingException("Paid bookings can only be cancelled up to "
                            + BookingRules.CANCEL_DEADLINE_HOURS + " hours before they start.");
                }
                String sql = "UPDATE bookings SET status = 'Cancelled' WHERE booking_id = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setInt(1, bookingId);
                    ps.executeUpdate();
                }
                conn.commit();
            } catch (BookingException | SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    /** Reads one booking (with slots) and locks its row until the transaction ends. */
    private Booking lockBooking(Connection conn, int bookingId, int userId) throws SQLException {
        String sql = BOOKING_SELECT + "WHERE b.booking_id = ? AND b.user_id = ? FOR UPDATE";
        Booking b;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                b = mapBooking(rs);
            }
        }
        loadDetails(conn, b);
        return b;
    }

    private Booking loadBooking(Connection conn, int bookingId, int userId) throws SQLException {
        String sql = BOOKING_SELECT + "WHERE b.booking_id = ? AND b.user_id = ?";
        Booking b;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                b = mapBooking(rs);
            }
        }
        loadDetails(conn, b);
        return b;
    }

    /** Fills in the booked slots and rented equipment of a booking. */
    private void loadDetails(Connection conn, Booking booking) throws SQLException {
        String slotSql = "SELECT ts.slot_id, ts.facility_id, ts.start_time, ts.end_time, ts.status "
                       + "FROM booking_slots bs JOIN time_slots ts ON ts.slot_id = bs.slot_id "
                       + "WHERE bs.booking_id = ? ORDER BY ts.start_time";
        try (PreparedStatement ps = conn.prepareStatement(slotSql)) {
            ps.setInt(1, booking.getBookingId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    booking.getSlots().add(mapSlot(rs));
                }
            }
        }

        String eqSql = "SELECT e.equipment_id, e.name, e.unit_fee, be.quantity "
                     + "FROM booking_equipment be JOIN equipment e ON e.equipment_id = be.equipment_id "
                     + "WHERE be.booking_id = ? ORDER BY e.name";
        try (PreparedStatement ps = conn.prepareStatement(eqSql)) {
            ps.setInt(1, booking.getBookingId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BookedEquipment be = new BookedEquipment();
                    be.setEquipmentId(rs.getInt("equipment_id"));
                    be.setName(rs.getString("name"));
                    be.setUnitFee(rs.getBigDecimal("unit_fee"));
                    be.setQuantity(rs.getInt("quantity"));
                    booking.getEquipment().add(be);
                }
            }
        }
    }

    private static Booking mapBooking(ResultSet rs) throws SQLException {
        Booking b = new Booking();
        b.setBookingId(rs.getInt("booking_id"));
        b.setUserId(rs.getInt("user_id"));
        b.setFacilityId(rs.getInt("facility_id"));
        b.setBookingDate(rs.getDate("booking_date").toLocalDate());
        b.setTotalFee(rs.getBigDecimal("total_fee"));
        b.setStatus(rs.getString("status"));
        b.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        Timestamp paid = rs.getTimestamp("paid_at");
        b.setPaidAt(paid == null ? null : paid.toLocalDateTime());
        b.setFacilityName(rs.getString("facility_name"));
        b.setFacilityLocation(rs.getString("location"));
        return b;
    }

    // ------------------------------------------------------------------
    //  Helpers used inside the booking transaction
    // ------------------------------------------------------------------

    private Facility lockFacility(Connection conn, int facilityId) throws SQLException {
        String sql = "SELECT facility_id, category_id, name, location, capacity, rate_per_hour, "
                   + "status, open_time, close_time FROM facilities WHERE facility_id = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, facilityId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapFacility(rs) : null;
            }
        }
    }

    private List<TimeSlot> loadSlots(Connection conn, int facilityId, List<Integer> slotIds) throws SQLException {
        String sql = "SELECT slot_id, facility_id, start_time, end_time, status FROM time_slots "
                   + "WHERE facility_id = ? AND slot_id IN (" + placeholders(slotIds.size()) + ") "
                   + "ORDER BY start_time";
        List<TimeSlot> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, facilityId);
            for (int i = 0; i < slotIds.size(); i++) {
                ps.setInt(i + 2, slotIds.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapSlot(rs));
                }
            }
        }
        return list;
    }

    /** Labels (e.g. "18:00 - 19:00") of chosen slots already held by an active booking that day. */
    private List<String> findTakenSlots(Connection conn, LocalDate date, List<Integer> slotIds) throws SQLException {
        String sql = "SELECT DISTINCT ts.slot_id, ts.facility_id, ts.start_time, ts.end_time, ts.status "
                   + "FROM booking_slots bs "
                   + "JOIN bookings b ON b.booking_id = bs.booking_id "
                   + "JOIN time_slots ts ON ts.slot_id = bs.slot_id "
                   + "WHERE b.booking_date = ? AND " + ACTIVE_BOOKING + " "
                   + "AND bs.slot_id IN (" + placeholders(slotIds.size()) + ") "
                   + "ORDER BY ts.start_time";
        List<String> taken = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(date));
            for (int i = 0; i < slotIds.size(); i++) {
                ps.setInt(i + 2, slotIds.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    taken.add(mapSlot(rs).getLabel());
                }
            }
        }
        return taken;
    }

    private List<BookedEquipment> loadEquipment(Connection conn, int facilityId,
                                                Map<Integer, Integer> equipmentQty)
            throws SQLException, BookingException {
        if (equipmentQty == null || equipmentQty.isEmpty()) {
            return Collections.emptyList();
        }
        List<Integer> ids = new ArrayList<>(equipmentQty.keySet());
        String sql = "SELECT e.equipment_id, e.name, e.unit_fee "
                   + "FROM equipment e JOIN facilities f ON e.category_id = f.category_id "
                   + "WHERE f.facility_id = ? AND e.status = 'available' "
                   + "AND e.equipment_id IN (" + placeholders(ids.size()) + ")";
        Map<Integer, BookedEquipment> found = new LinkedHashMap<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, facilityId);
            for (int i = 0; i < ids.size(); i++) {
                ps.setInt(i + 2, ids.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BookedEquipment be = new BookedEquipment();
                    be.setEquipmentId(rs.getInt("equipment_id"));
                    be.setName(rs.getString("name"));
                    be.setUnitFee(rs.getBigDecimal("unit_fee"));
                    be.setQuantity(equipmentQty.get(be.getEquipmentId()));
                    found.put(be.getEquipmentId(), be);
                }
            }
        }
        if (found.size() != ids.size()) {
            throw new BookingException("One of the selected equipment items is no longer available for this facility.");
        }
        return new ArrayList<>(found.values());
    }

    private int insertBooking(Connection conn, int userId, int facilityId, LocalDate date, BigDecimal total)
            throws SQLException {
        String sql = "INSERT INTO bookings (user_id, facility_id, booking_date, total_fee, status, created_at) "
                   + "VALUES (?, ?, ?, ?, 'Pending', ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, userId);
            ps.setInt(2, facilityId);
            ps.setDate(3, Date.valueOf(date));
            ps.setBigDecimal(4, total);
            ps.setTimestamp(5, Timestamp.valueOf(LocalDateTime.now()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    private void insertBookingSlots(Connection conn, int bookingId, List<Integer> slotIds) throws SQLException {
        String sql = "INSERT INTO booking_slots (booking_id, slot_id) VALUES (?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int slotId : slotIds) {
                ps.setInt(1, bookingId);
                ps.setInt(2, slotId);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private void insertBookingEquipment(Connection conn, int bookingId, List<BookedEquipment> rented)
            throws SQLException {
        if (rented.isEmpty()) {
            return;
        }
        String sql = "INSERT INTO booking_equipment (booking_id, equipment_id, quantity) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (BookedEquipment be : rented) {
                ps.setInt(1, bookingId);
                ps.setInt(2, be.getEquipmentId());
                ps.setInt(3, be.getQuantity());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    // ------------------------------------------------------------------
    //  Small utilities
    // ------------------------------------------------------------------

    /** True if the slot on that date starts now or earlier. */
    static boolean isPast(LocalDate date, LocalTime start) {
        LocalDate today = LocalDate.now();
        return date.isBefore(today) || (date.equals(today) && !start.isAfter(LocalTime.now()));
    }

    private static String placeholders(int n) {
        StringJoiner sj = new StringJoiner(", ");
        for (int i = 0; i < n; i++) {
            sj.add("?");
        }
        return sj.toString();
    }

    private static Facility mapFacility(ResultSet rs) throws SQLException {
        Facility f = new Facility();
        f.setFacilityId(rs.getInt("facility_id"));
        f.setCategoryId(rs.getInt("category_id"));
        f.setName(rs.getString("name"));
        f.setLocation(rs.getString("location"));
        f.setCapacity(rs.getInt("capacity"));
        f.setRatePerHour(rs.getBigDecimal("rate_per_hour"));
        f.setStatus(rs.getString("status"));
        f.setOpenTime(rs.getTime("open_time").toLocalTime());
        f.setCloseTime(rs.getTime("close_time").toLocalTime());
        return f;
    }

    private static TimeSlot mapSlot(ResultSet rs) throws SQLException {
        TimeSlot s = new TimeSlot();
        s.setSlotId(rs.getInt("slot_id"));
        s.setFacilityId(rs.getInt("facility_id"));
        s.setStartTime(rs.getTime("start_time").toLocalTime());
        s.setEndTime(rs.getTime("end_time").toLocalTime());
        s.setStatus(rs.getString("status"));
        return s;
    }
}
