package com.sportbooking.util;

import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;

/**
 * Builds the Hibernate SessionFactory ONCE for the whole website.
 *
 * Same steps as the Week 11 lecture (new Configuration().configure() ... buildSessionFactory()),
 * but kept in one place: building a SessionFactory is slow, so every request reuses this one
 * and only opens a short-lived Session:
 *
 *     try (Session session = HibernateUtil.getSessionFactory().openSession()) {
 *         Transaction tx = session.beginTransaction();
 *         ...
 *         tx.commit();
 *     }
 *
 * Settings (database, username, password, entity list) are in src/main/resources/hibernate.cfg.xml.
 */
public final class HibernateUtil {

    private static volatile SessionFactory sessionFactory;

    private HibernateUtil() {}

    public static SessionFactory getSessionFactory() {
        if (sessionFactory == null) {
            synchronized (HibernateUtil.class) {
                if (sessionFactory == null) {
                    sessionFactory = new Configuration().configure().buildSessionFactory();
                }
            }
        }
        return sessionFactory;
    }

    /** Called when the website stops (see HibernateListener). */
    public static void shutdown() {
        if (sessionFactory != null) {
            sessionFactory.close();
            sessionFactory = null;
        }
    }
}
