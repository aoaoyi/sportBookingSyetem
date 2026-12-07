package com.sportbooking.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalTime;

/** One row of the facilities table (only the fields the booking pages need). */
public class Facility implements Serializable {
    private static final long serialVersionUID = 1L;

    private int facilityId;
    private int categoryId;
    private String name;
    private String location;
    private int capacity;
    private BigDecimal ratePerHour;
    private String status;          // "available" / "unavailable"
    private LocalTime openTime;
    private LocalTime closeTime;

    public Facility() {}

    public boolean isAvailable() { return "available".equals(status); }

    public int getFacilityId() { return facilityId; }
    public void setFacilityId(int facilityId) { this.facilityId = facilityId; }

    public int getCategoryId() { return categoryId; }
    public void setCategoryId(int categoryId) { this.categoryId = categoryId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public int getCapacity() { return capacity; }
    public void setCapacity(int capacity) { this.capacity = capacity; }

    public BigDecimal getRatePerHour() { return ratePerHour; }
    public void setRatePerHour(BigDecimal ratePerHour) { this.ratePerHour = ratePerHour; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalTime getOpenTime() { return openTime; }
    public void setOpenTime(LocalTime openTime) { this.openTime = openTime; }

    public LocalTime getCloseTime() { return closeTime; }
    public void setCloseTime(LocalTime closeTime) { this.closeTime = closeTime; }
}
