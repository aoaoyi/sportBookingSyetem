package com.sportbooking.dao;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.sportbooking.entity.FacilityCategory;

/** Facility categories (racket sports, team sports ...) - admin CRUD. */
public class CategoryDAO extends AdminBaseDAO {

    public List<FacilityCategory> findAll() {
        return read(s -> s.createQuery("from FacilityCategory c order by c.name", FacilityCategory.class)
                          .getResultList());
    }

    /** categoryId -> number of facilities in that category */
    public Map<Integer, Long> facilityCounts() {
        return read(s -> toMap(s.createQuery(
                "select f.category.categoryId, count(f) from Facility f group by f.category.categoryId",
                Object[].class).getResultList()));
    }

    /** categoryId -> number of equipment items for that category */
    public Map<Integer, Long> equipmentCounts() {
        return read(s -> toMap(s.createQuery(
                "select e.category.categoryId, count(e) from Equipment e "
              + "where e.category is not null group by e.category.categoryId",
                Object[].class).getResultList()));
    }

    public void add(String name, String description) {
        write(s -> {
            checkNameFree(s, name, -1);
            FacilityCategory c = new FacilityCategory();
            c.setName(name);
            c.setDescription(description);
            s.persist(c);
            return null;
        });
    }

    public void update(int id, String name, String description) {
        write(s -> {
            FacilityCategory c = require(s.get(FacilityCategory.class, id), "The category");
            checkNameFree(s, name, id);
            c.setName(name);                 // saved automatically when the transaction commits
            c.setDescription(description);
            return null;
        });
    }

    /** A category that still has facilities cannot be deleted. Its equipment becomes "all categories". */
    public void delete(int id) {
        write(s -> {
            FacilityCategory c = require(s.get(FacilityCategory.class, id), "The category");
            long facilities = s.createQuery(
                    "select count(f) from Facility f where f.category.categoryId = :id", Long.class)
                .setParameter("id", id).getSingleResult();
            if (facilities > 0) {
                throw new UserError("\"" + c.getName() + "\" still has " + facilities
                        + " facilit" + (facilities == 1 ? "y" : "ies")
                        + ". Move or delete them first.");
            }
            s.remove(c);
            return null;
        });
    }

    private static void checkNameFree(org.hibernate.Session s, String name, int exceptId) {
        long same = s.createQuery(
                "select count(c) from FacilityCategory c where lower(c.name) = lower(:name) and c.categoryId <> :id",
                Long.class)
            .setParameter("name", name)
            .setParameter("id", exceptId)
            .getSingleResult();
        if (same > 0) {
            throw new UserError("A category called \"" + name + "\" already exists.");
        }
    }

    static Map<Integer, Long> toMap(List<Object[]> rows) {
        Map<Integer, Long> map = new HashMap<>();
        for (Object[] row : rows) {
            map.put((Integer) row[0], ((Number) row[1]).longValue());
        }
        return map;
    }
}
