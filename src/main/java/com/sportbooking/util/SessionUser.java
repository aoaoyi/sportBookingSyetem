package com.sportbooking.util;

import com.sportbooking.model.Role;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/**
 * Reads the logged-in user from the session.
 *
 * Agreement with member A (login): after a successful login the session holds
 *   "userId" : Integer  -> accounts.account_id
 *   "role"   : String   -> "user" or "admin"
 * If member A uses different names, only this class needs to change.
 */
public class SessionUser {

    public static final String ATTR_USER_ID = "userId";
    public static final String ATTR_EMAIL = "email";
    public static final String ATTR_ROLE = "role";

    /** Page to send people to when they must log in first. */
    public static final String LOGIN_PAGE = "login.jsp";

    private SessionUser() {}

    public static Integer getUserId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return null;
        }
        Object id = session.getAttribute(ATTR_USER_ID);
        return (id instanceof Integer) ? (Integer) id : null;
    }

    public static String getEmail(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return null;
        }
        Object email = session.getAttribute(ATTR_EMAIL);
        return (email instanceof String) ? (String) email : null;
    }
    
    public static boolean isAdmin(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session != null && "ADMIN".equals(session.getAttribute(ATTR_ROLE));
    }
    
    public static Role getRole(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) return Role.GUEST;
        Object r = session.getAttribute(ATTR_ROLE);
        if (r instanceof String s) {
            try {
                return Role.valueOf(s);
            } catch (IllegalArgumentException e) {
                return Role.GUEST;
            }
        }
        return Role.GUEST;
    }
}
