package com.sportbooking.servlet.admin;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import com.sportbooking.dao.AdminBookingDAO;
import com.sportbooking.entity.Facility;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * GET /admin  - Admin Dashboard.
 *
 * Shows the usage chart (bookings per facility) and the 8 links to the management pages.
 * Optional parameter: year (default: this year). The month and facility are chosen in the
 * browser, so the servlet sends the data of the whole year at once (as JSON) and the page
 * can switch charts without reloading.
 *
 * Access control (admins only) is done by member A's filter on /admin/*.
 */
@WebServlet("/admin")
public class AdminDashboardServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final AdminBookingDAO bookingDAO = new AdminBookingDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        LocalDate today = LocalDate.now();
        int year = parseInt(request.getParameter("year"), today.getYear());
        if (year < 2000 || year > 2100) {
            year = today.getYear();
        }
        // default month: this month when looking at this year, otherwise January
        int month = (year == today.getYear()) ? today.getMonthValue() : 1;

        try {
            List<Facility> facilities = bookingDAO.getFacilities();
            Map<Integer, int[][]> counts = bookingDAO.getDailyCounts(year);

            request.setAttribute("chartJson", toJson(year, facilities, counts));
            request.setAttribute("years", bookingDAO.getYears());
            request.setAttribute("year", year);
            request.setAttribute("month", month);
        } catch (RuntimeException e) {
            log("Could not load dashboard statistics", e);
            request.setAttribute("adminError", "Could not load the usage statistics. Please try again.");
        }

        request.getRequestDispatcher("/WEB-INF/views/admin/dashboard.jsp").forward(request, response);
    }

    /**
     * Builds the chart data, e.g.
     * {"year":2026,"facilities":[{"id":1,"name":"Gym"}],"counts":{"1":[[0,2,...],[...],...]}}
     * counts[facilityId][month 0..11][day 0..30]
     */
    private static String toJson(int year, List<Facility> facilities, Map<Integer, int[][]> counts) {
        StringBuilder json = new StringBuilder();
        json.append("{\"year\":").append(year).append(",\"facilities\":[");
        for (int i = 0; i < facilities.size(); i++) {
            Facility f = facilities.get(i);
            if (i > 0) json.append(',');
            json.append("{\"id\":").append(f.getFacilityId())
                .append(",\"name\":\"").append(jsonText(f.getName())).append("\"}");
        }
        json.append("],\"counts\":{");
        boolean firstFacility = true;
        for (Map.Entry<Integer, int[][]> entry : counts.entrySet()) {
            if (!firstFacility) json.append(',');
            firstFacility = false;
            json.append('"').append(entry.getKey()).append("\":[");
            int[][] months = entry.getValue();
            for (int m = 0; m < months.length; m++) {
                if (m > 0) json.append(',');
                json.append('[');
                for (int d = 0; d < months[m].length; d++) {
                    if (d > 0) json.append(',');
                    json.append(months[m][d]);
                }
                json.append(']');
            }
            json.append(']');
        }
        json.append("}}");
        return json.toString();
    }

    /** Makes a name safe inside a JSON string that sits in a <script> tag. */
    private static String jsonText(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("<", "\\u003c").replace(">", "\\u003e")
                .replace("\n", "\\n").replace("\r", "");
    }

    private static int parseInt(String value, int fallback) {
        try {
            return value == null ? fallback : Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
