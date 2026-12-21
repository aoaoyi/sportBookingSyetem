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
 * Simulated payment (no real payment gateway).
 *   POST /pay   id=<bookingId>   -> Pending becomes Confirmed
 */
@WebServlet("/pay")
public class PaymentServlet extends HttpServlet {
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
            dao.markPaid(bookingId, userId);
            request.getSession().setAttribute(AvailabilityServlet.FLASH_SUCCESS,
                    "Payment received. Your booking is confirmed.");
        } catch (BookingException e) {
            request.getSession().setAttribute(AvailabilityServlet.FLASH_ERROR, e.getMessage());
        } catch (SQLException e) {
            log("Payment failed for booking " + bookingId, e);
            request.getSession().setAttribute(AvailabilityServlet.FLASH_ERROR,
                    "The payment could not be processed because of a system error. Please try again.");
        }
        response.sendRedirect(request.getContextPath() + "/booking-details?id=" + bookingId);
    }
}
