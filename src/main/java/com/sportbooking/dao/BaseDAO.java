package com.sportbooking.dao;

import java.util.function.Consumer;
import java.util.function.Function;

import org.hibernate.Session;
import org.hibernate.Transaction;

import com.sportbooking.util.HibernateUtil;

public abstract class BaseDAO {
	protected <T> T read(Function<Session, T> work) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return work.apply(session);
        }
    }

    protected <T> T write(Function<Session, T> work) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                T result = work.apply(session);
                tx.commit();
                return result;
            } catch (RuntimeException e) {
                if (tx.isActive()) tx.rollback();
                throw e;
            }
        }
    }

    protected void writeVoid(Consumer<Session> work) {
        write(session -> { work.accept(session); return null; });
    }
}
