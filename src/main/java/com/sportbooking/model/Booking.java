package com.sportbooking.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.sportbooking.util.BookingRules;

/** One row of bookings, together with its time slots and rented equipment. */
public class Booking implements Serializable {
    private static final long serialVersionUID = 1L;

    private int bookingId;
    private int userId;
    private int facilityId;
    private String facilityName;
    private String facilityLocation;
    private LocalDate bookingDate;
    private BigDecimal totalFee;
    private String status;              // Pending / Confirmed / Completed / Cancelled
    private LocalDateTime createdAt;    // when the user made the booking
    private LocalDateTime paidAt;       // when it was paid (null if not paid)
    private List<TimeSlot> slots = new ArrayList<>();
    private List<BookedEquipment> equipment = new ArrayList<>();

    public Booking() {}

    /** Reference number shown to the user, e.g. BK000012 */
    public String getReference() {
        return String.format("BK%06d", bookingId);
    }

    public String getStatusLabel() {
        return BookingRules.label(status);
    }

    /** When the first booked slot starts. */
    public LocalDateTime getStartDateTime() {
        if (slots.isEmpty()) return bookingDate.atStartOfDay();
        return bookingDate.atTime(slots.get(0).getStartTime());
    }

    /** When the last booked slot ends. */
    public LocalDateTime getEndDateTime() {
        if (slots.isEmpty()) return bookingDate.atStartOfDay();
        return bookingDate.atTime(slots.get(slots.size() - 1).getEndTime());
    }

    /** Pending bookings must be paid before this moment, otherwise they are cancelled automatically. */
    public LocalDateTime getPaymentDeadline() {
        LocalDateTime byWindow = createdAt.plusHours(BookingRules.PAYMENT_WINDOW_HOURS);
        LocalDateTime start = getStartDateTime();
        return byWindow.isBefore(start) ? byWindow : start;
    }

    /** Confirmed bookings can be cancelled until this moment. */
    public LocalDateTime getCancelDeadline() {
        return getStartDateTime().minusHours(BookingRules.CANCEL_DEADLINE_HOURS);
    }

    public boolean isPending()   { return BookingRules.PENDING.equals(status); }
    public boolean isConfirmed() { return BookingRules.CONFIRMED.equals(status); }

    /** Can the user still pay for it? */
    public boolean canPay(LocalDateTime now) {
        return isPending() && now.isBefore(getPaymentDeadline());
    }

    /**
     * Can the user cancel it now?
     *  - Pending (not paid yet): any time before it starts
     *  - Confirmed (paid): until CANCEL_DEADLINE_HOURS before it starts
     */
    public boolean canCancel(LocalDateTime now) {
        if (isPending()) {
            return now.isBefore(getStartDateTime());
        }
        if (isConfirmed()) {
            return !now.isAfter(getCancelDeadline());
        }
        return false;
    }

    /** Upcoming = still Pending or Confirmed and not finished yet. */
    public boolean isUpcoming(LocalDateTime now) {
        return (isPending() || isConfirmed()) && now.isBefore(getEndDateTime());
    }

    public int getBookingId() { return bookingId; }
    public void setBookingId(int bookingId) { this.bookingId = bookingId; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public int getFacilityId() { return facilityId; }
    public void setFacilityId(int facilityId) { this.facilityId = facilityId; }

    public String getFacilityName() { return facilityName; }
    public void setFacilityName(String facilityName) { this.facilityName = facilityName; }

    public String getFacilityLocation() { return facilityLocation; }
    public void setFacilityLocation(String facilityLocation) { this.facilityLocation = facilityLocation; }

    public LocalDate getBookingDate() { return bookingDate; }
    public void setBookingDate(LocalDate bookingDate) { this.bookingDate = bookingDate; }

    public BigDecimal getTotalFee() { return totalFee; }
    public void setTotalFee(BigDecimal totalFee) { this.totalFee = totalFee; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getPaidAt() { return paidAt; }
    public void setPaidAt(LocalDateTime paidAt) { this.paidAt = paidAt; }

    public List<TimeSlot> getSlots() { return slots; }
    public void setSlots(List<TimeSlot> slots) { this.slots = slots; }

    public List<BookedEquipment> getEquipment() { return equipment; }
    public void setEquipment(List<BookedEquipment> equipment) { this.equipment = equipment; }
}
