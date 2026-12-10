package com.sportbooking.entity;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Table equipment - an add-on that can be rented with a booking (racket, ball ...). */
@Entity
@Table(name = "equipment")
public class Equipment {

    public static final String AVAILABLE = "available";
    public static final String UNAVAILABLE = "unavailable";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "equipment_id")
    private Integer equipmentId;

    /** ERD: Facility Categories 1 --applies to-- N Equipment (may be empty). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private FacilityCategory category;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "unit_fee", nullable = false, precision = 8, scale = 2)
    private BigDecimal unitFee;

    /** Total stock owned. Rented (in the current time slot) + loanable = quantity. */
    @Column(name = "quantity", nullable = false)
    private Integer quantity = 0;

    /** Kept in step with quantity: available if quantity > 0 (set by the admin DAO). */
    @Column(name = "status", nullable = false, columnDefinition = "enum('available','unavailable')")
    private String status = AVAILABLE;

    @Column(name = "graph", length = 255)
    private String graph;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    public Equipment() {}

    public Integer getEquipmentId() { return equipmentId; }
    public void setEquipmentId(Integer equipmentId) { this.equipmentId = equipmentId; }
    public FacilityCategory getCategory() { return category; }
    public void setCategory(FacilityCategory category) { this.category = category; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public BigDecimal getUnitFee() { return unitFee; }
    public void setUnitFee(BigDecimal unitFee) { this.unitFee = unitFee; }
    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getGraph() { return graph; }
    public void setGraph(String graph) { this.graph = graph; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
