package com.sportbooking.dao;

import java.util.List;

import org.hibernate.query.Query;

import com.sportbooking.entity.Faq;

/**
 * Read-only FAQ queries for the public FAQ page (PublicFaqServlet).
 * Admin changes to FAQs go through FaqDAO.
 */
public class PublicFaqDAO extends BaseDAO {

    /** All categories that have at least one question, A to Z. */
    public List<String> findCategories() {
        return read(s -> s.createQuery(
                "select distinct f.category from Faq f order by f.category", String.class)
                .getResultList());
    }

    /**
     * Questions to show.
     * @param category only this category, or null for all
     * @param sort     "category_asc" (default), "category_desc" or "question"
     */
    public List<Faq> find(String category, String sort) {
        String orderBy;
        if ("category_desc".equals(sort)) {
            orderBy = "f.category desc, f.question";
        } else if ("question".equals(sort)) {
            orderBy = "f.question, f.category";
        } else {
            orderBy = "f.category, f.question";
        }

        String hql = "select f from Faq f"
                   + (category != null ? " where f.category = :category" : "")
                   + " order by " + orderBy;

        return read(s -> {
            Query<Faq> q = s.createQuery(hql, Faq.class);
            if (category != null) {
                q.setParameter("category", category);
            }
            return q.getResultList();
        });
    }
}
