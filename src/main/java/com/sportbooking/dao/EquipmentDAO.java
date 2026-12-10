package com.sportbooking.dao;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import com.sportbooking.entity.Equipment;
import com.sportbooking.entity.FacilityCategory;

/** Rental equipment (rackets, balls ...) - admin CRUD and stock. */
public class EquipmentDAO extends AdminBaseDAO {

    public List<Equipment> findAll() {
        return read(s -> s.createQuery(
                "select e from Equipment e left join fetch e.category order by e.name", Equipment.class)
            .getResultList());
    }

    /** equipmentId -> number of bookings that ever rented it (an item with history cannot be deleted) */
    public Map<Integer, Long> usageCounts() {
        return read(s -> CategoryDAO.toMap(s.createQuery(
                "select be.equipment.equipmentId, count(be) from BookingEquipment be "
              + "group by be.equipment.equipmentId", Object[].class).getResultList()));
    }

    /** categoryId may be null = the item is not tied to a category. */
    public void add(Equipment data, Integer categoryId) {
        write(s -> {
            Equipment e = new Equipment();
            copy(data, e);
            e.setCategory(categoryId == null ? null
                    : require(s.get(FacilityCategory.class, categoryId), "The category"));
            s.persist(e);
            return null;
        });
    }

    public void update(int id, Equipment data, Integer categoryId) {
        write(s -> {
            Equipment e = require(s.get(Equipment.class, id), "The equipment item");
            copy(data, e);
            e.setCategory(categoryId == null ? null
                    : require(s.get(FacilityCategory.class, categoryId), "The category"));
            return null;
        });
    }

    /** Every time slot used by any facility (start, end), without repeats, earliest first. */
    public List<LocalTime[]> slotRanges() {
        return read(s -> s.createQuery(
                "select distinct t.startTime, t.endTime from TimeSlot t order by t.startTime, t.endTime",
                Object[].class).getResultList()
            .stream().map(r -> new LocalTime[] { (LocalTime) r[0], (LocalTime) r[1] }).toList());
    }

    /**
     * equipmentId -> number of items lent out in this time slot: the equipment of every booking
     * (not cancelled) on that date that has a slot overlapping [start, end).
     * "exists" makes sure a booking is counted once even if two of its slots overlap.
     */
    public Map<Integer, Long> rentedIn(LocalDate date, LocalTime start, LocalTime end) {
        return read(s -> CategoryDAO.toMap(s.createQuery(
                "select be.equipment.equipmentId, sum(be.quantity) from BookingEquipment be join be.booking b "
              + "where b.bookingDate = :date and b.status <> 'Cancelled' "
              + "and exists (select slot.slotId from Booking b2 join b2.slots slot "
              + "            where b2.bookingId = b.bookingId and slot.startTime < :end and slot.endTime > :start) "
              + "group by be.equipment.equipmentId", Object[].class)
            .setParameter("date", date)
            .setParameter("start", start)
            .setParameter("end", end)
            .getResultList()));
    }

    /** An item that was rented in a booking cannot be deleted; mark it unavailable instead. */
    public void delete(int id) {
        write(s -> {
            Equipment e = require(s.get(Equipment.class, id), "The equipment item");
            long used = s.createQuery(
                    "select count(be) from BookingEquipment be where be.equipment.equipmentId = :id", Long.class)
                .setParameter("id", id).getSingleResult();
            if (used > 0) {
                throw new UserError("\"" + e.getName() + "\" was rented in " + used + " booking"
                        + (used == 1 ? "" : "s") + " and cannot be deleted. Set its total stock to 0 instead.");
            }
            s.remove(e);
            return null;
        });
    }

    private static void copy(Equipment from, Equipment to) {
        to.setName(from.getName());
        to.setUnitFee(from.getUnitFee());
        to.setQuantity(from.getQuantity());
        // status follows the stock, so C's booking page only lists items we actually own
        to.setStatus(from.getQuantity() > 0 ? Equipment.AVAILABLE : Equipment.UNAVAILABLE);
        to.setGraph(from.getGraph());
        to.setDescription(from.getDescription());
    }
}
