package com.sportbooking.servlet.user;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.sportbooking.dao.BookingDAO;
import com.sportbooking.model.Booking;
import com.sportbooking.util.SessionUser;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * My Bookings page.
 *   GET /my-bookings
 * Upcoming = Pending or Confirmed and not finished; History = everything else
 * (Completed, Cancelled, and finished ones).
 */
@WebServlet("/my-bookings")
public class MyBookingsServlet extends HttpServlet {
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

        BookingDetailsServlet.moveFlash(request);
        LocalDateTime now = LocalDateTime.now();
        List<Booking> upcoming = new ArrayList<>();
        List<Booking> history = new ArrayList<>();
        try {
            for (Booking b : dao.getBookingsForUser(userId)) {
                if (b.isUpcoming(now)) {
                    upcoming.add(0, b);      // soonest first
                } else {
                    history.add(b);          // newest first
                }
            }
        } catch (SQLException e) {
            log("Could not load bookings for user " + userId, e);
            request.setAttribute(AvailabilityServlet.FLASH_ERROR,
                    "Your bookings could not be loaded. Please try again later.");
        }
        upcoming.sort((a, b) -> a.getStartDateTime().compareTo(b.getStartDateTime()));

        request.setAttribute("upcoming", upcoming);
        request.setAttribute("history", history);
        request.setAttribute("now", now);
        request.getRequestDispatcher("/WEB-INF/views/user/my-bookings.jsp").forward(request, response);
    }
}
