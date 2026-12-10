package com.sportbooking.servlet.admin;

import java.math.BigDecimal;

import com.sportbooking.dao.AdminBaseDAO.UserError;
import com.sportbooking.dao.CategoryDAO;
import com.sportbooking.dao.FacilityDAO;
import com.sportbooking.entity.Facility;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;

/** /admin/facilities - list, add, edit, delete facilities and mark them (un)available. */
@WebServlet("/admin/facilities")
public class AdminFacilityServlet extends AdminBaseServlet {

    private static final long serialVersionUID = 1L;

    private final FacilityDAO dao = new FacilityDAO();
    private final CategoryDAO categoryDAO = new CategoryDAO();

    @Override
    protected String view() {
        return "/WEB-INF/views/admin/facilities.jsp";
    }

    @Override
    protected void loadPage(HttpServletRequest request) {
        request.setAttribute("facilities", dao.findAll());
        request.setAttribute("categories", categoryDAO.findAll());
        request.setAttribute("bookingCounts", dao.bookingCounts());
    }

    @Override
    protected String handle(String action, HttpServletRequest request) {
        switch (action == null ? "" : action) {
            case "add": {
                Facility data = readForm(request);
                dao.add(data, id(request, "categoryId"));
                return "Facility \"" + data.getName() + "\" was added. Add its time slots under Manage Time Slots.";
            }
            case "edit": {
                Facility data = readForm(request);
                dao.update(id(request, "id"), data, id(request, "categoryId"));
                return "Facility \"" + data.getName() + "\" was updated.";
            }
            case "status": {
                String status = status(request);
                dao.setStatus(id(request, "id"), status);
                return "available".equals(status)
                        ? "The facility is available for booking again."
                        : "The facility is now unavailable (users cannot book it).";
            }
            case "delete":
                dao.delete(id(request, "id"));
                return "The facility was deleted.";
            default:
                throw new UserError("Unknown action.");
        }
    }

    /** Reads and checks all fields of the facility form. */
    private static Facility readForm(HttpServletRequest request) {
        Facility f = new Facility();
        f.setName(required(request, "name", "Name", 100));
        f.setLocation(required(request, "location", "Location", 150));
        f.setCapacity(intRange(request, "capacity", "Capacity", 1, 1000));
        f.setRatePerHour(money(request, "ratePerHour", "Rate per hour", new BigDecimal("999999.99")));
        f.setStatus(status(request));
        f.setOpenTime(time(request, "openTime", "Opening time"));
        f.setCloseTime(time(request, "closeTime", "Closing time"));
        if (!f.getCloseTime().isAfter(f.getOpenTime())) {
            throw new UserError("Closing time must be after opening time.");
        }
        f.setFacilityRules(optional(request, "facilityRules", "Rules", 5000));
        f.setGraph(optional(request, "graph", "Image path", 255));
        f.setDescription(optional(request, "description", "Description", 5000));
        return f;
    }
}
