package com.sportbooking.servlet.admin;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

import com.sportbooking.dao.AdminBaseDAO.UserError;
import com.sportbooking.dao.AdminBookingDAO;
import com.sportbooking.util.BookingRules;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;

/**
 * /admin/bookings - all bookings with user info, filters, and status change
 * (Confirmed / Cancelled / Completed).
 *
 * Filters (all optional, sent with GET): facilityId, status, from, to, q (name / email / ID / booking no.)
 */
@WebServlet("/admin/bookings")
public class AdminBookingServlet extends AdminBaseServlet {

    private static final long serialVersionUID = 1L;

    private final AdminBookingDAO dao = new AdminBookingDAO();

    @Override
    protected String view() {
        return "/WEB-INF/views/admin/bookings.jsp";
    }

    @Override
    protected void loadPage(HttpServletRequest request) {
        dao.refreshStatuses();   // unpaid -> Cancelled, finished -> Completed

        Integer facilityId = optionalId(text(request, "facilityId"));
        String status = text(request, "status");
        if (status != null && !AdminBookingDAO.ADMIN_STATUSES.contains(status)) {
            status = null;
        }
        LocalDate from = optionalDate(text(request, "from"));
        LocalDate to = optionalDate(text(request, "to"));
        String q = text(request, "q");
        if (q != null && q.length() > 100) {
            q = q.substring(0, 100);
        }

        request.setAttribute("bookings", dao.search(facilityId, status, from, to, q));
        request.setAttribute("facilities", dao.getFacilities());
        // echo the filters back into the form
        request.setAttribute("fFacilityId", facilityId);
        request.setAttribute("fStatus", status);
        request.setAttribute("fFrom", from);
        request.setAttribute("fTo", to);
        request.setAttribute("fQ", q);
    }

    /** Go back to the list with the same filters as before. */
    @Override
    protected String afterPost(HttpServletRequest request) {
        String back = text(request, "back");
        // only accept our own simple query strings
        if (back != null && back.matches("[A-Za-z0-9=&%+._\\-]{0,300}")) {
            return request.getServletPath() + "?" + back;
        }
        return request.getServletPath();
    }

    @Override
    protected String handle(String action, HttpServletRequest request) {
        if ("status".equals(action)) {
            int id = id(request, "id");
            String status = text(request, "status");
            dao.changeStatus(id, status);
            if (BookingRules.PENDING.equals(status)) {
                return "Booking " + AdminBookingDAO.reference(id) + " is awaiting payment again. The user has "
                        + BookingRules.PAYMENT_WINDOW_HOURS + " hours to pay.";
            }
            return "Booking " + AdminBookingDAO.reference(id) + " is now " + status + ".";
        }
        throw new UserError("Unknown action.");
    }

    private static Integer optionalId(String value) {
        return value != null && value.matches("\\d{1,9}") ? Integer.valueOf(value) : null;
    }

    private static LocalDate optionalDate(String value) {
        try {
            return value == null ? null : LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
