package com.sportbooking.servlet.user;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.sportbooking.dao.BookingDAO;
import com.sportbooking.dao.BookingException;
import com.sportbooking.util.BookingRules;
import com.sportbooking.util.SessionUser;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Receives the booking form.
 *
 *   POST /book   facilityId, date, slotId (one or more), qty_<equipmentId>
 *
 * Success -> booking is saved as Pending, redirect to /booking-details?id=<bookingId> to pay
 * Failure -> redirect back to /availability with the error message.
 * (Redirecting after POST stops a page refresh from booking twice.)
 */
@WebServlet("/book")
public class BookingServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    private final BookingDAO dao = new BookingDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.sendRedirect(request.getContextPath() + "/availability");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding("UTF-8");

        String facilityParam = request.getParameter("facilityId");
        String dateParam = request.getParameter("date");

        // 1. only logged-in users (not admins) may book
        Integer userId = SessionUser.getUserId(request);
        if (userId == null) {
            response.sendRedirect(request.getContextPath() + "/" + SessionUser.LOGIN_PAGE);
            return;
        }
        if (SessionUser.isAdmin(request)) {
            backWithError(request, response, facilityParam, dateParam,
                    "Admin accounts cannot make bookings. Please log in with a user account.");
            return;
        }

        // 2. read and check the input
        Integer facilityId = AvailabilityServlet.parseInt(facilityParam);
        if (facilityId == null) {
            backWithError(request, response, null, null, "Please choose a facility.");
            return;
        }

        LocalDate date;
        try {
            date = LocalDate.parse(dateParam);
        } catch (DateTimeParseException | NullPointerException e) {
            backWithError(request, response, facilityParam, null, "Please choose a valid date.");
            return;
        }
        LocalDate today = LocalDate.now();
        if (date.isBefore(today)) {
            backWithError(request, response, facilityParam, null, "You cannot book a date in the past.");
            return;
        }
        if (date.isAfter(today.plusDays(BookingRules.MAX_DAYS_AHEAD))) {
            backWithError(request, response, facilityParam, null,
                    "Bookings open at most " + BookingRules.MAX_DAYS_AHEAD + " days ahead.");
            return;
        }

        List<Integer> slotIds = new ArrayList<>();
        String[] slotParams = request.getParameterValues("slotId");
        if (slotParams != null) {
            Set<Integer> unique = new LinkedHashSet<>();
            for (String s : slotParams) {
                Integer id = AvailabilityServlet.parseInt(s);
                if (id == null) {
                    backWithError(request, response, facilityParam, dateParam, "Invalid time slot.");
                    return;
                }
                unique.add(id);
            }
            slotIds.addAll(unique);
        }
        if (slotIds.isEmpty()) {
            backWithError(request, response, facilityParam, dateParam, "Please select at least one time slot.");
            return;
        }

        Map<Integer, Integer> equipmentQty = new LinkedHashMap<>();
        Enumeration<String> names = request.getParameterNames();
        while (names.hasMoreElements()) {
            String name = names.nextElement();
            if (!name.startsWith("qty_")) {
                continue;
            }
            Integer equipmentId = AvailabilityServlet.parseInt(name.substring(4));
            String raw = request.getParameter(name);
            Integer qty = (raw == null || raw.isBlank()) ? Integer.valueOf(0) : AvailabilityServlet.parseInt(raw);
            if (equipmentId == null || qty == null || qty < 0 || qty > BookingRules.MAX_EQUIPMENT_QTY) {
                backWithError(request, response, facilityParam, dateParam,
                        "Equipment quantity must be a whole number between 0 and " + BookingRules.MAX_EQUIPMENT_QTY + ".");
                return;
            }
            if (qty > 0) {
                equipmentQty.put(equipmentId, qty);
            }
        }

        // 3. create the booking (the DAO re-checks everything inside a transaction)
        try {
            int bookingId = dao.createBooking(userId, facilityId, date, slotIds, equipmentQty);
            request.getSession().setAttribute(AvailabilityServlet.FLASH_SUCCESS,
                    "Your slots are reserved. Please complete payment to confirm the booking.");
            response.sendRedirect(request.getContextPath() + "/booking-details?id=" + bookingId);
        } catch (BookingException e) {
            backWithError(request, response, facilityParam, dateParam, e.getMessage());
        } catch (SQLException e) {
            log("Booking failed", e);
            backWithError(request, response, facilityParam, dateParam,
                    "The booking could not be saved because of a system error. Please try again.");
        }
    }

    private void backWithError(HttpServletRequest request, HttpServletResponse response,
                               String facilityId, String date, String message) throws IOException {
        request.getSession().setAttribute(AvailabilityServlet.FLASH_ERROR, message);
        StringBuilder url = new StringBuilder(request.getContextPath()).append("/availability");
        String sep = "?";
        if (facilityId != null && !facilityId.isBlank()) {
            url.append(sep).append("facilityId=").append(URLEncoder.encode(facilityId, StandardCharsets.UTF_8));
            sep = "&";
        }
        if (date != null && !date.isBlank()) {
            url.append(sep).append("date=").append(URLEncoder.encode(date, StandardCharsets.UTF_8));
        }
        response.sendRedirect(url.toString());
    }
}
