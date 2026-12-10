package com.sportbooking.entity;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

/** Table facilities - a bookable facility (court, pool, gym ...). */
@Entity
@Table(name = "facilities")
public class Facility {

    public static final String AVAILABLE = "available";
    public static final String UNAVAILABLE = "unavailable";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "facility_id")
    private Integer facilityId;

    /** ERD: Facility Categories 1 --categorises-- N Facility */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private FacilityCategory category;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "location", nullable = false, length = 150)
    private String location;

    @Column(name = "capacity", nullable = false)
    private Integer capacity;

    @Column(name = "rate_per_hour", nullable = false, precision = 8, scale = 2)
    private BigDecimal ratePerHour;

    /** "available" or "unavailable" (e.g. under maintenance). */
    @Column(name = "status", nullable = false, columnDefinition = "enum('available','unavailable')")
    private String status = AVAILABLE;

    @Column(name = "open_time", nullable = false)
    private LocalTime openTime;

    @Column(name = "close_time", nullable = false)
    private LocalTime closeTime;

    @Column(name = "facility_rules", columnDefinition = "TEXT")
    private String facilityRules;

    /** Image path, e.g. images/badminton1.jpg */
    @Column(name = "graph", length = 255)
    private String graph;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    /** ERD: Facility 1 --has-- N TimeSlot */
    @OneToMany(mappedBy = "facility", fetch = FetchType.LAZY)
    @OrderBy("startTime")
    private List<TimeSlot> timeSlots = new ArrayList<>();

    public Facility() {}

    public boolean isAvailable() { return AVAILABLE.equals(status); }

    public Integer getFacilityId() { return facilityId; }
    public void setFacilityId(Integer facilityId) { this.facilityId = facilityId; }
    public FacilityCategory getCategory() { return category; }
    public void setCategory(FacilityCategory category) { this.category = category; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public Integer getCapacity() { return capacity; }
    public void setCapacity(Integer capacity) { this.capacity = capacity; }
    public BigDecimal getRatePerHour() { return ratePerHour; }
    public void setRatePerHour(BigDecimal ratePerHour) { this.ratePerHour = ratePerHour; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalTime getOpenTime() { return openTime; }
    public void setOpenTime(LocalTime openTime) { this.openTime = openTime; }
    public LocalTime getCloseTime() { return closeTime; }
    public void setCloseTime(LocalTime closeTime) { this.closeTime = closeTime; }
    public String getFacilityRules() { return facilityRules; }
    public void setFacilityRules(String facilityRules) { this.facilityRules = facilityRules; }
    public String getGraph() { return graph; }
    public void setGraph(String graph) { this.graph = graph; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public List<TimeSlot> getTimeSlots() { return timeSlots; }
    public void setTimeSlots(List<TimeSlot> timeSlots) { this.timeSlots = timeSlots; }
}
