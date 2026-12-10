package com.sportbooking.dao;

import java.util.List;

import com.sportbooking.entity.Admin;
import com.sportbooking.entity.Faq;

/** Questions and answers of the FAQ page - admin CRUD. */
public class FaqDAO extends AdminBaseDAO {

    /** All FAQs grouped by category, in the order they were added. */
    public List<Faq> findAll() {
        return read(s -> s.createQuery(
                "select f from Faq f join fetch f.admin order by f.category, f.faqId", Faq.class)
            .getResultList());
    }

    /** Categories already used, for the suggestions in the form. */
    public List<String> categories() {
        return read(s -> s.createQuery(
                "select distinct f.category from Faq f order by f.category", String.class)
            .getResultList());
    }

    public void add(String question, String answer, String category, int adminId) {
        write(s -> {
            Faq f = new Faq();
            f.setQuestion(question);
            f.setAnswer(answer);
            f.setCategory(category);
            f.setAdmin(require(s.get(Admin.class, adminId), "The admin account"));
            s.persist(f);
            return null;
        });
    }

    public void update(int id, String question, String answer, String category) {
        write(s -> {
            Faq f = require(s.get(Faq.class, id), "The question");
            f.setQuestion(question);
            f.setAnswer(answer);
            f.setCategory(category);
            return null;
        });
    }

    public void delete(int id) {
        write(s -> {
            s.remove(require(s.get(Faq.class, id), "The question"));
            return null;
        });
    }
}
