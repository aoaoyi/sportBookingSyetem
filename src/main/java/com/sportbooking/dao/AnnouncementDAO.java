package com.sportbooking.dao;

import java.util.List;
import java.time.LocalDate;

import com.sportbooking.entity.Admin;
import com.sportbooking.entity.Announcement;
import com.sportbooking.entity.Facility;

/** Homepage announcements (closures, events ...) - admin CRUD. */
public class AnnouncementDAO extends AdminBaseDAO {

    /** All announcements, newest start date first, with the facility and the admin who posted them. */
    public List<Announcement> findAll() {
        return read(s -> s.createQuery(
                "select a from Announcement a join fetch a.admin left join fetch a.facility "
              + "order by a.startDate desc, a.announcementId desc", Announcement.class)
            .getResultList());
    }

    public List<Announcement> findActive(LocalDate today) {
        return read(s -> s.createQuery(
                "select a from Announcement a "
              + "left join fetch a.facility "
              + "where a.startDate <= :today "
              + "and a.endDate >= :today "
              + "order by a.startDate desc, a.announcementId desc",
                Announcement.class)
            .setParameter("today", today)
            .getResultList());
    }

    /** facilityId may be null = a general announcement. */
    public void add(Announcement data, Integer facilityId, int adminId) {
        write(s -> {
            Announcement a = new Announcement();
            copy(data, a);
            a.setFacility(facilityId == null ? null : require(s.get(Facility.class, facilityId), "The facility"));
            a.setAdmin(require(s.get(Admin.class, adminId), "The admin account"));
            s.persist(a);
            return null;
        });
    }

    /** The admin who first posted it stays the same. */
    public void update(int id, Announcement data, Integer facilityId) {
        write(s -> {
            Announcement a = require(s.get(Announcement.class, id), "The announcement");
            copy(data, a);
            a.setFacility(facilityId == null ? null : require(s.get(Facility.class, facilityId), "The facility"));
            return null;
        });
    }

    public void delete(int id) {
        write(s -> {
            s.remove(require(s.get(Announcement.class, id), "The announcement"));
            return null;
        });
    }

    private static void copy(Announcement from, Announcement to) {
        to.setTitle(from.getTitle());
        to.setContent(from.getContent());
        to.setStartDate(from.getStartDate());
        to.setEndDate(from.getEndDate());
    }
}
