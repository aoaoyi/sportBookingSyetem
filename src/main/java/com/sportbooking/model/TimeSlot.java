package com.sportbooking.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * One row of time_slots, plus two values that depend on the chosen date:
 * booked (someone already holds it that day) and past (the start time has gone).
 */
public class TimeSlot implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");

    private int slotId;
    private int facilityId;
    private LocalTime startTime;
    private LocalTime endTime;
    private String status;          // "available" / "unavailable" (closed by admin)
    private boolean booked;
    private boolean past;

    public TimeSlot() {}

    /** Can the user tick this slot? */
    public boolean isSelectable() {
        return "available".equals(status) && !booked && !past;
    }

    /** e.g. "18:00 - 19:00" */
    public String getLabel() {
        return startTime.format(HH_MM) + " - " + endTime.format(HH_MM);
    }

    /** Length of the slot in hours, e.g. 1.00 or 1.50 */
    public BigDecimal getHours() {
        long minutes = Duration.between(startTime, endTime).toMinutes();
        return BigDecimal.valueOf(minutes).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
    }

    public int getSlotId() { return slotId; }
    public void setSlotId(int slotId) { this.slotId = slotId; }

    public int getFacilityId() { return facilityId; }
    public void setFacilityId(int facilityId) { this.facilityId = facilityId; }

    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }

    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public boolean isBooked() { return booked; }
    public void setBooked(boolean booked) { this.booked = booked; }

    public boolean isPast() { return past; }
    public void setPast(boolean past) { this.past = past; }
}
