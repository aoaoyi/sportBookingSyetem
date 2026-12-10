package com.sportbooking.servlet.admin;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

import com.sportbooking.dao.AdminBaseDAO.UserError;
import com.sportbooking.dao.CategoryDAO;
import com.sportbooking.dao.EquipmentDAO;
import com.sportbooking.entity.Equipment;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;

/**
 * /admin/equipment - list, add, edit, delete rental equipment.
 * Rented = items lent out in the time slot ?atDate=2026-12-11&slot=09:00-10:00 (default: the slot now);
 * loanable = total stock - rented. Status is Available while loanable > 0.
 */
@WebServlet("/admin/equipment")
public class AdminEquipmentServlet extends AdminBaseServlet {

    private static final long serialVersionUID = 1L;

    private final EquipmentDAO dao = new EquipmentDAO();
    private final CategoryDAO categoryDAO = new CategoryDAO();

    @Override
    protected String view() {
        return "/WEB-INF/views/admin/equipment.jsp";
    }

    @Override
    protected void loadPage(HttpServletRequest request) {
        request.setAttribute("equipment", dao.findAll());
        request.setAttribute("categories", categoryDAO.findAll());
        request.setAttribute("usageCounts", dao.usageCounts());

        LocalDateTime now = LocalDateTime.now();
        LocalDate atDate = parseDate(text(request, "atDate"), now.toLocalDate());
        List<LocalTime[]> ranges = dao.slotRanges();
        LocalTime[] chosen = chooseSlot(ranges, text(request, "slot"), now.toLocalTime());
        request.setAttribute("atDate", atDate);
        request.setAttribute("slotRanges", ranges);
        request.setAttribute("slotStart", chosen == null ? null : chosen[0]);
        request.setAttribute("slotEnd", chosen == null ? null : chosen[1]);
        request.setAttribute("rented", chosen == null ? Map.of() : dao.rentedIn(atDate, chosen[0], chosen[1]));
    }

    /** The slot from the URL ("09:00-10:00"), else the slot we are in now, else the first slot of the day. */
    private static LocalTime[] chooseSlot(List<LocalTime[]> ranges, String wanted, LocalTime now) {
        if (ranges.isEmpty()) return null;
        for (LocalTime[] r : ranges) {
            if ((r[0] + "-" + r[1]).equals(wanted)) return r;
        }
        for (LocalTime[] r : ranges) {
            if (!now.isBefore(r[0]) && now.isBefore(r[1])) return r;
        }
        return ranges.get(0);
    }

    /** After saving, come back to the same date and time slot. */
    @Override
    protected String afterPost(HttpServletRequest request) {
        String date = text(request, "atDate"), slot = text(request, "slot");
        if (date != null && slot != null
                && date.matches("\\d{4}-\\d{2}-\\d{2}") && slot.matches("\\d{2}:\\d{2}-\\d{2}:\\d{2}")) {
            return request.getServletPath() + "?atDate=" + date + "&slot=" + slot;
        }
        return request.getServletPath();
    }

    private static LocalDate parseDate(String value, LocalDate fallback) {
        try { return value == null ? fallback : LocalDate.parse(value); }
        catch (DateTimeParseException e) { return fallback; }
    }

    @Override
    protected String handle(String action, HttpServletRequest request) {
        switch (action == null ? "" : action) {
            case "add": {
                Equipment data = readForm(request);
                dao.add(data, categoryId(request));
                return "\"" + data.getName() + "\" was added.";
            }
            case "edit": {
                Equipment data = readForm(request);
                dao.update(id(request, "id"), data, categoryId(request));
                return "\"" + data.getName() + "\" was updated.";
            }
            case "delete":
                dao.delete(id(request, "id"));
                return "The equipment item was deleted.";
            default:
                throw new UserError("Unknown action.");
        }
    }

    private static Equipment readForm(HttpServletRequest request) {
        Equipment e = new Equipment();
        e.setName(required(request, "name", "Name", 100));
        e.setUnitFee(money(request, "unitFee", "Rental fee", new BigDecimal("999999.99")));
        e.setQuantity(intRange(request, "quantity", "Total stock", 0, 9999));
        e.setGraph(optional(request, "graph", "Image path", 255));
        e.setDescription(optional(request, "description", "Description", 5000));
        return e;
    }

    /** Empty = not tied to a category. */
    private static Integer categoryId(HttpServletRequest request) {
        return text(request, "categoryId") == null ? null : id(request, "categoryId");
    }
}
