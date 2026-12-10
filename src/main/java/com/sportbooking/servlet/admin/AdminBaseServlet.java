package com.sportbooking.servlet.admin;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;

import com.sportbooking.dao.AdminBaseDAO.UserError;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Shared flow of every admin management page (member D):
 *
 *   GET  -> loadPage() puts the data into the request -> forward to the JSP (RequestDispatcher)
 *   POST -> handle(action) adds / edits / deletes      -> redirect back to the list page
 *
 * Redirecting after a POST (Post/Redirect/Get) means refreshing the page does not submit the
 * form a second time. The result message is kept in the session for that one redirect
 * ("flash message") and shown as a green or red alert.
 */
public abstract class AdminBaseServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private static final String FLASH_OK = "adminFlashOk";
    private static final String FLASH_ERROR = "adminFlashError";

    /** JSP of this page, e.g. "/WEB-INF/views/admin/categories.jsp" */
    protected abstract String view();

    /** Puts the data of the page into request attributes. */
    protected abstract void loadPage(HttpServletRequest request);

    /** Runs one form action ("add", "edit", "delete" ...) and returns the success message. */
    protected abstract String handle(String action, HttpServletRequest request);

    /** Where to go after a POST. Default: the same page. */
    protected String afterPost(HttpServletRequest request) {
        return request.getServletPath();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession();
        request.setAttribute("adminMessage", session.getAttribute(FLASH_OK));
        request.setAttribute("adminError", session.getAttribute(FLASH_ERROR));
        session.removeAttribute(FLASH_OK);
        session.removeAttribute(FLASH_ERROR);

        try {
            loadPage(request);
        } catch (UserError e) {
            request.setAttribute("adminError", e.getMessage());
        } catch (RuntimeException e) {
            log("Admin page failed to load", e);
            request.setAttribute("adminError", "Could not load the data from the database.");
        }
        request.getRequestDispatcher(view()).forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession();
        try {
            String message = handle(text(request, "action"), request);
            session.setAttribute(FLASH_OK, message);
        } catch (UserError e) {
            session.setAttribute(FLASH_ERROR, e.getMessage());
        } catch (RuntimeException e) {
            log("Admin action failed", e);
            session.setAttribute(FLASH_ERROR, "Something went wrong while saving. Please try again.");
        }
        response.sendRedirect(request.getContextPath() + afterPost(request));
    }

    // ------------------------------------------------------------------
    //  Reading and checking form fields (server-side validation;
    //  the same rules are also checked in the browser by admin.js)
    // ------------------------------------------------------------------

    /** Trimmed text, or null if empty. */
    protected static String text(HttpServletRequest request, String name) {
        String v = request.getParameter(name);
        if (v == null) return null;
        v = v.trim();
        return v.isEmpty() ? null : v;
    }

    /** Required text with a maximum length. */
    protected static String required(HttpServletRequest request, String name, String label, int maxLength) {
        String v = text(request, name);
        if (v == null) {
            throw new UserError(label + " is required.");
        }
        if (v.length() > maxLength) {
            throw new UserError(label + " must be at most " + maxLength + " characters.");
        }
        return v;
    }

    /** Optional text with a maximum length (null if empty). */
    protected static String optional(HttpServletRequest request, String name, String label, int maxLength) {
        String v = text(request, name);
        if (v != null && v.length() > maxLength) {
            throw new UserError(label + " must be at most " + maxLength + " characters.");
        }
        return v;
    }

    protected static int id(HttpServletRequest request, String name) {
        try {
            return Integer.parseInt(text(request, name));
        } catch (NumberFormatException | NullPointerException e) {
            throw new UserError("Invalid request: missing " + name + ".");
        }
    }

    protected static int intRange(HttpServletRequest request, String name, String label, int min, int max) {
        int v;
        try {
            v = Integer.parseInt(text(request, name));
        } catch (NumberFormatException | NullPointerException e) {
            throw new UserError(label + " must be a whole number.");
        }
        if (v < min || v > max) {
            throw new UserError(label + " must be between " + min + " and " + max + ".");
        }
        return v;
    }

    /** Money amount 0.00 - max with at most 2 decimals. */
    protected static BigDecimal money(HttpServletRequest request, String name, String label, BigDecimal max) {
        BigDecimal v;
        try {
            v = new BigDecimal(text(request, name));
        } catch (NumberFormatException | NullPointerException e) {
            throw new UserError(label + " must be a number, e.g. 10.00.");
        }
        if (v.signum() < 0 || v.compareTo(max) > 0) {
            throw new UserError(label + " must be between 0 and " + max.toPlainString() + ".");
        }
        if (v.scale() > 2) {
            throw new UserError(label + " can have at most 2 decimal places.");
        }
        return v;
    }

    protected static LocalTime time(HttpServletRequest request, String name, String label) {
        try {
            return LocalTime.parse(text(request, name));
        } catch (DateTimeParseException | NullPointerException e) {
            throw new UserError(label + " must be a time, e.g. 08:00.");
        }
    }

    protected static LocalDate date(HttpServletRequest request, String name, String label) {
        try {
            return LocalDate.parse(text(request, name));
        } catch (DateTimeParseException | NullPointerException e) {
            throw new UserError(label + " must be a date, e.g. 2026-12-25.");
        }
    }

    /** Account id of the logged-in admin, or null (login is member A's part). */
    protected static Integer loggedInAdmin(HttpServletRequest request) {
        return com.sportbooking.util.SessionUser.isAdmin(request)
                ? com.sportbooking.util.SessionUser.getUserId(request) : null;
    }

    /** "available" or "unavailable" */
    protected static String status(HttpServletRequest request) {
        String v = text(request, "status");
        if (!"available".equals(v) && !"unavailable".equals(v)) {
            throw new UserError("Status must be available or unavailable.");
        }
        return v;
    }
}
