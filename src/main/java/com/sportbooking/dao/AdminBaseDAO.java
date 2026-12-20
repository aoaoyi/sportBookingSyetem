package com.sportbooking.dao;

import java.util.function.Function;

import org.hibernate.Session;
import org.hibernate.Transaction;

import com.sportbooking.util.HibernateUtil;

/**
 * Shared code of the admin DAOs (member D).
 *
 *   read(...)  - opens a Session, runs a query, closes the Session
 *   write(...) - the same inside a Transaction: begin -> work -> commit (rollback on error),
 *                exactly the steps of the Week 11 lecture (beginTransaction / persist / commit).
 */
public abstract class AdminBaseDAO extends BaseDAO{

    /**
     * An error the admin should see, e.g. "This category still has 3 facilities".
     * The servlet shows its message in a red alert box.
     */
    public static class UserError extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public UserError(String message) {
            super(message);
        }
    }

    //read and write functions extended from BaseDAO
    
    /**
     * The admin who publishes an announcement / FAQ: the logged-in admin (from the session).
     * Until member A's login is finished nobody is logged in, so the first admin account
     * in the database is used instead.
     */
    public int resolveAdminId(Integer loggedInAdminId) {
        return read(s -> {
            if (loggedInAdminId != null && s.get(com.sportbooking.entity.Admin.class, loggedInAdminId) != null) {
                return loggedInAdminId;
            }
            Integer first = s.createQuery("select min(a.accountId) from Admin a", Integer.class).getSingleResult();
            if (first == null) {
                throw new UserError("There is no admin account in the database.");
            }
            return first;
        });
    }

    /** Throws a UserError if the entity was not found (e.g. deleted in another tab). */
    protected static <T> T require(T entity, String what) {
        if (entity == null) {
            throw new UserError(what + " was not found. It may have been deleted already.");
        }
        return entity;
    }
}
