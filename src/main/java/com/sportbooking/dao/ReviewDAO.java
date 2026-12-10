package com.sportbooking.dao;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.sportbooking.entity.Review;

/**
 * Reviews written by users. The admin can read and delete them (e.g. offensive comments)
 * but not edit them - a review stays the user's own words.
 */
public class ReviewDAO extends AdminBaseDAO {

    /** Reviews, optionally only for one facility and/or one star rating, newest first. */
    public List<Review> find(Integer facilityId, Integer rating) {
        return read(s -> {
            StringBuilder hql = new StringBuilder(
                    "select r from Review r join fetch r.user join fetch r.facility f where 1 = 1");
            if (facilityId != null) hql.append(" and f.facilityId = :fid");
            if (rating != null)     hql.append(" and r.rating = :rating");
            hql.append(" order by r.reviewId desc");
            var query = s.createQuery(hql.toString(), Review.class);
            if (facilityId != null) query.setParameter("fid", facilityId);
            if (rating != null)     query.setParameter("rating", rating);
            return query.getResultList();
        });
    }

    /** Facility name -> { number of reviews, average rating }, best rated first. */
    public Map<String, double[]> averages() {
        return read(s -> {
            Map<String, double[]> map = new LinkedHashMap<>();
            for (Object[] row : s.createQuery(
                    "select r.facility.name, count(r), avg(r.rating) from Review r "
                  + "group by r.facility.name order by avg(r.rating) desc", Object[].class).getResultList()) {
                map.put((String) row[0], new double[] { ((Number) row[1]).doubleValue(), ((Number) row[2]).doubleValue() });
            }
            return map;
        });
    }

    public void delete(int id) {
        write(s -> {
            s.remove(require(s.get(Review.class, id), "The review"));
            return null;
        });
    }
}
