package com.sportbooking.dao;

import java.util.List;
import java.util.Map;

import com.sportbooking.entity.Facility;
import com.sportbooking.entity.FacilityCategory;

/** Facilities (courts, pool, gym ...) - admin CRUD and maintenance status. */
public class FacilityDAO extends AdminBaseDAO {

    /** All facilities with their category, ordered by category and name. */
    public List<Facility> findAll() {
        return read(s -> s.createQuery(
                "select f from Facility f join fetch f.category c order by c.name, f.name", Facility.class)
            .getResultList());
    }

    public Facility findById(int id) {
        return read(s -> s.createQuery(
                "select f from Facility f join fetch f.category where f.facilityId = :id", Facility.class)
            .setParameter("id", id)
            .getResultStream().findFirst().orElse(null));
    }

    /** facilityId -> number of bookings (any status) */
    public Map<Integer, Long> bookingCounts() {
        return read(s -> CategoryDAO.toMap(s.createQuery(
                "select b.facility.facilityId, count(b) from Booking b group by b.facility.facilityId",
                Object[].class).getResultList()));
    }

    /** Saves a new facility. "data" holds the values typed in the form. */
    public void add(Facility data, int categoryId) {
        write(s -> {
            Facility f = new Facility();
            copy(data, f);
            f.setCategory(require(s.get(FacilityCategory.class, categoryId), "The category"));
            s.persist(f);
            return null;
        });
    }

    public void update(int id, Facility data, int categoryId) {
        write(s -> {
            Facility f = require(s.get(Facility.class, id), "The facility");
            copy(data, f);
            f.setCategory(require(s.get(FacilityCategory.class, categoryId), "The category"));
            return null;
        });
    }

    /** Mark as "available" or "unavailable" (e.g. under maintenance). Users cannot book unavailable facilities. */
    public void setStatus(int id, String status) {
        write(s -> {
            Facility f = require(s.get(Facility.class, id), "The facility");
            f.setStatus(status);
            return null;
        });
    }

    /**
     * A facility with bookings cannot be deleted (the bookings would lose their facility);
     * mark it as unavailable instead. Deleting removes its time slots and reviews too.
     */
    public void delete(int id) {
        write(s -> {
            Facility f = require(s.get(Facility.class, id), "The facility");
            long bookings = s.createQuery(
                    "select count(b) from Booking b where b.facility.facilityId = :id", Long.class)
                .setParameter("id", id).getSingleResult();
            if (bookings > 0) {
                throw new UserError("\"" + f.getName() + "\" has " + bookings + " booking"
                        + (bookings == 1 ? "" : "s") + " and cannot be deleted. "
                        + "Mark it as unavailable instead.");
            }
            s.remove(f);
            return null;
        });
    }

    private static void copy(Facility from, Facility to) {
        to.setName(from.getName());
        to.setLocation(from.getLocation());
        to.setCapacity(from.getCapacity());
        to.setRatePerHour(from.getRatePerHour());
        to.setStatus(from.getStatus());
        to.setOpenTime(from.getOpenTime());
        to.setCloseTime(from.getCloseTime());
        to.setFacilityRules(from.getFacilityRules());
        to.setGraph(from.getGraph());
        to.setDescription(from.getDescription());
    }
}
