package com.sportbooking.servlet.user;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

import com.sportbooking.dao.BookingDAO;
import com.sportbooking.model.Equipment;
import com.sportbooking.model.Facility;
import com.sportbooking.model.TimeSlot;
import com.sportbooking.util.BookingRules;
import com.sportbooking.util.SessionUser;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Availability & Booking page.
 *
 *   GET /availability                          -> choose a facility and date
 *   GET /availability?facilityId=3&date=2026-12-20
 *                                              -> show the slot grid for that day
 *
 * Other pages can link here directly, e.g. the Facilities page:
 *   <a href="availability?facilityId=3">Book now</a>
 */
@WebServlet("/availability")
public class AvailabilityServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    /** Session keys for one-time messages shown after a redirect. */
    public static final String FLASH_ERROR = "bookingError";
    public static final String FLASH_SUCCESS = "bookingMessage";

    private final BookingDAO dao = new BookingDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        LocalDate today = LocalDate.now();
        LocalDate maxDate = today.plusDays(BookingRules.MAX_DAYS_AHEAD);

        // error passed back from BookingServlet (shown once, then removed)
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute(FLASH_ERROR) != null) {
            request.setAttribute("error", session.getAttribute(FLASH_ERROR));
            session.removeAttribute(FLASH_ERROR);
        }

        // date: default today, must be within the booking window
        LocalDate date = today;
        String dateParam = request.getParameter("date");
        if (dateParam != null && !dateParam.isBlank()) {
            try {
                date = LocalDate.parse(dateParam);
                if (date.isBefore(today)) {
                    request.setAttribute("error", "You cannot book a date in the past. Showing today instead.");
                    date = today;
                } else if (date.isAfter(maxDate)) {
                    request.setAttribute("error", "Bookings open at most " + BookingRules.MAX_DAYS_AHEAD
                            + " days ahead. Showing today instead.");
                    date = today;
                }
            } catch (DateTimeParseException e) {
                request.setAttribute("error", "Invalid date. Showing today instead.");
            }
        }

        try {
            List<Facility> facilities = dao.getAllFacilities();
            request.setAttribute("facilities", facilities);

            Integer facilityId = parseInt(request.getParameter("facilityId"));
            if (facilityId != null) {
                Facility facility = dao.getFacility(facilityId);
                if (facility == null) {
                    request.setAttribute("error", "That facility does not exist.");
                } else {
                    request.setAttribute("facility", facility);
                    if (facility.isAvailable()) {
                        List<TimeSlot> slots = dao.getSlotsWithAvailability(facilityId, date);
                        List<Equipment> equipment = dao.getEquipmentForFacility(facilityId);
                        request.setAttribute("slots", slots);
                        request.setAttribute("equipment", equipment);
                    }
                }
            }
        } catch (SQLException e) {
            log("Could not load availability", e);
            request.setAttribute("error", "The booking system is temporarily unavailable. Please try again later.");
        }

        request.setAttribute("date", date);
        request.setAttribute("minDate", today);
        request.setAttribute("maxDate", maxDate);
        request.setAttribute("loggedIn", SessionUser.getUserId(request) != null);
        request.setAttribute("isAdmin", SessionUser.isAdmin(request));
        request.getRequestDispatcher("/WEB-INF/views/user/availability.jsp").forward(request, response);
    }

    static Integer parseInt(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Integer.valueOf(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
