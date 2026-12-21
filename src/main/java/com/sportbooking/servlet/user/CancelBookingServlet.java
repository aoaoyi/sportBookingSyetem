package com.sportbooking.servlet.user;

import java.io.IOException;
import java.sql.SQLException;

import com.sportbooking.dao.BookingDAO;
import com.sportbooking.dao.BookingException;
import com.sportbooking.util.SessionUser;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Cancels one of the user's bookings.
 *   POST /cancel-booking   id=<bookingId>   [from=details]
 * The cancellation rules are checked in BookingDAO.cancelBooking().
 */
@WebServlet("/cancel-booking")
public class CancelBookingServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    private final BookingDAO dao = new BookingDAO();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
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

        try {
            dao.cancelBooking(bookingId, userId);
            request.getSession().setAttribute(AvailabilityServlet.FLASH_SUCCESS,
                    String.format("Booking BK%06d has been cancelled.", bookingId));
        } catch (BookingException e) {
            request.getSession().setAttribute(AvailabilityServlet.FLASH_ERROR, e.getMessage());
        } catch (SQLException e) {
            log("Cancel failed for booking " + bookingId, e);
            request.getSession().setAttribute(AvailabilityServlet.FLASH_ERROR,
                    "The booking could not be cancelled because of a system error. Please try again.");
        }

        String back = "details".equals(request.getParameter("from"))
                ? "/booking-details?id=" + bookingId
                : "/my-bookings";
        response.sendRedirect(request.getContextPath() + back);
    }
}
