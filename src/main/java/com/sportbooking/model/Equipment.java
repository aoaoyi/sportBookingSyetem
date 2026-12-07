package com.sportbooking.model;

import java.io.Serializable;
import java.math.BigDecimal;

/** One row of the equipment table (rentable add-ons such as rackets or balls). */
public class Equipment implements Serializable {
    private static final long serialVersionUID = 1L;

    private int equipmentId;
    private int categoryId;
    private String name;
    private BigDecimal unitFee;
    private String status;
    private String description;

    public Equipment() {}

    public int getEquipmentId() { return equipmentId; }
    public void setEquipmentId(int equipmentId) { this.equipmentId = equipmentId; }

    public int getCategoryId() { return categoryId; }
    public void setCategoryId(int categoryId) { this.categoryId = categoryId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public BigDecimal getUnitFee() { return unitFee; }
    public void setUnitFee(BigDecimal unitFee) { this.unitFee = unitFee; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
