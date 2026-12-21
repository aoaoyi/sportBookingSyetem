package com.sportbooking.servlet.user;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDateTime;

import com.sportbooking.dao.BookingDAO;
import com.sportbooking.model.Booking;
import com.sportbooking.util.SessionUser;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Details of one booking: shown right after booking (with the Pay button),
 * after paying, and when opened from My Bookings.
 *   GET /booking-details?id=12
 * A user can only open their own bookings.
 */
@WebServlet("/booking-details")
public class BookingDetailsServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    private final BookingDAO dao = new BookingDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        Integer userId = SessionUser.getUserId(request);
        if (userId == null) {
            response.sendRedirect(request.getContextPath() + "/" + SessionUser.LOGIN_PAGE);
            return;
        }

        Integer bookingId = AvailabilityServlet.parseInt(request.getParameter("id"));
        if (bookingId == null) {
            response.sendRedirect(request.getContextPath() + "/my-bookings");
            return;
        }

        moveFlash(request);
        try {
            Booking booking = dao.getBookingForUser(bookingId, userId);
            if (booking == null) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND, "Booking not found");
                return;
            }
            request.setAttribute("booking", booking);
            request.setAttribute("now", LocalDateTime.now());
            request.getRequestDispatcher("/WEB-INF/views/user/booking-details.jsp").forward(request, response);
        } catch (SQLException e) {
            log("Could not load booking " + bookingId, e);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Could not load the booking");
        }
    }

    /** Copies one-time messages from the session into the request and removes them. */
    static void moveFlash(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) return;
        for (String key : new String[] { AvailabilityServlet.FLASH_ERROR, AvailabilityServlet.FLASH_SUCCESS }) {
            Object value = session.getAttribute(key);
            if (value != null) {
                request.setAttribute(key, value);
                session.removeAttribute(key);
            }
        }
    }
}
