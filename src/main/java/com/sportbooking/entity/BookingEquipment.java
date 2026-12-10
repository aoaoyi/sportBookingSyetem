package com.sportbooking.entity;

import java.io.Serializable;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

/**
 * Table booking_equipment - the "rents" relationship of the ERD (Booking M:N Equipment).
 * It has its own column (quantity), so it is an entity with a composite primary key
 * (booking_id, equipment_id) instead of a plain @ManyToMany.
 */
@Entity
@Table(name = "booking_equipment")
public class BookingEquipment {

    @EmbeddedId
    private Id id = new Id();

    @MapsId("bookingId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id")
    private Booking booking;

    @MapsId("equipmentId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "equipment_id")
    private Equipment equipment;

    @Column(name = "quantity", nullable = false)
    private Integer quantity;

    public BookingEquipment() {}

    public BookingEquipment(Booking booking, Equipment equipment, int quantity) {
        this.booking = booking;
        this.equipment = equipment;
        this.quantity = quantity;
    }

    public Id getId() { return id; }
    public Booking getBooking() { return booking; }
    public void setBooking(Booking booking) { this.booking = booking; }
    public Equipment getEquipment() { return equipment; }
    public void setEquipment(Equipment equipment) { this.equipment = equipment; }
    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }

    /** Composite primary key (booking_id, equipment_id). */
    @Embeddable
    public static class Id implements Serializable {
        private static final long serialVersionUID = 1L;

        @Column(name = "booking_id")
        private Integer bookingId;

        @Column(name = "equipment_id")
        private Integer equipmentId;

        public Id() {}

        public Integer getBookingId() { return bookingId; }
        public Integer getEquipmentId() { return equipmentId; }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Id)) return false;
            Id other = (Id) o;
            return Objects.equals(bookingId, other.bookingId) && Objects.equals(equipmentId, other.equipmentId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(bookingId, equipmentId);
        }
    }
}
