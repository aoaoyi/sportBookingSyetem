package com.sportbooking.model;

import java.io.Serializable;
import java.math.BigDecimal;

/** One equipment line inside a booking: what was rented and how many. */
public class BookedEquipment implements Serializable {
    private static final long serialVersionUID = 1L;

    private int equipmentId;
    private String name;
    private BigDecimal unitFee;
    private int quantity;

    public BookedEquipment() {}

    public BigDecimal getSubtotal() {
        return unitFee.multiply(BigDecimal.valueOf(quantity));
    }

    public int getEquipmentId() { return equipmentId; }
    public void setEquipmentId(int equipmentId) { this.equipmentId = equipmentId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public BigDecimal getUnitFee() { return unitFee; }
    public void setUnitFee(BigDecimal unitFee) { this.unitFee = unitFee; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
}
