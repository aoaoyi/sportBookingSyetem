package com.sportbooking.servlet.admin;

import java.time.LocalTime;
import java.util.List;

import com.sportbooking.dao.AdminBaseDAO.UserError;
import com.sportbooking.dao.FacilityDAO;
import com.sportbooking.dao.TimeSlotDAO;
import com.sportbooking.entity.Facility;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;

/**
 * /admin/timeslots?facilityId=1 - opening hours and time slots of one facility:
 * change hours, add / edit / delete slots, open or close a slot, generate slots.
 */
@WebServlet("/admin/timeslots")
public class AdminTimeSlotServlet extends AdminBaseServlet {

    private static final long serialVersionUID = 1L;

    private final TimeSlotDAO dao = new TimeSlotDAO();
    private final FacilityDAO facilityDAO = new FacilityDAO();

    @Override
    protected String view() {
        return "/WEB-INF/views/admin/timeslots.jsp";
    }

    @Override
    protected void loadPage(HttpServletRequest request) {
        List<Facility> facilities = facilityDAO.findAll();
        request.setAttribute("facilities", facilities);
        if (facilities.isEmpty()) {
            return;
        }
        // chosen facility, or the first one
        Facility chosen = facilities.get(0);
        String param = text(request, "facilityId");
        if (param != null) {
            for (Facility f : facilities) {
                if (param.equals(String.valueOf(f.getFacilityId()))) {
                    chosen = f;
                }
            }
        }
        request.setAttribute("facility", chosen);
        request.setAttribute("slots", dao.findByFacility(chosen.getFacilityId()));
        request.setAttribute("usageCounts", dao.usageCounts(chosen.getFacilityId()));
    }

    /** Stay on the same facility after saving. */
    @Override
    protected String afterPost(HttpServletRequest request) {
        String fid = text(request, "facilityId");
        return request.getServletPath() + (fid != null && fid.matches("\\d+") ? "?facilityId=" + fid : "");
    }

    /** Runs the action, then adds a note if the opening hours now have gaps without slots. */
    @Override
    protected String handle(String action, HttpServletRequest request) {
        String message = run(action, request);
        String fid = text(request, "facilityId");
        if (fid != null && fid.matches("\\d+")) {
            String gaps = dao.gapSummary(Integer.parseInt(fid));
            if (gaps != null) {
                message += " Note: no slot covers " + gaps + ".";
            }
        }
        return message;
    }

    private String run(String action, HttpServletRequest request) {
        switch (action == null ? "" : action) {
            case "hours": {
                LocalTime open = time(request, "openTime", "Opening time");
                LocalTime close = time(request, "closeTime", "Closing time");
                checkOrder(open, close, "Closing time must be after opening time.");
                long outside = dao.updateHours(id(request, "facilityId"), open, close);
                return "Opening hours were saved."
                        + (outside > 0 ? " Note: " + outside + " slot" + (outside == 1 ? " is" : "s are")
                                + " now outside the opening hours - close or delete " + (outside == 1 ? "it." : "them.")
                                : "");
            }
            case "add": {
                LocalTime start = time(request, "startTime", "Start time");
                LocalTime end = time(request, "endTime", "End time");
                checkOrder(start, end, "End time must be after start time.");
                dao.add(id(request, "facilityId"), start, end, status(request));
                return "Slot " + start + " - " + end + " was added.";
            }
            case "edit": {
                LocalTime start = time(request, "startTime", "Start time");
                LocalTime end = time(request, "endTime", "End time");
                checkOrder(start, end, "End time must be after start time.");
                dao.update(id(request, "id"), start, end, status(request));
                return "Slot " + start + " - " + end + " was updated.";
            }
            case "delete":
                dao.delete(id(request, "id"));
                return "The slot was deleted.";
            case "generate": {
                int minutes = intRange(request, "minutes", "Slot length", 15, 240);
                int created = dao.generate(id(request, "facilityId"), minutes);
                return created == 0
                        ? "No new slots were needed - the opening hours are already covered."
                        : created + " slot" + (created == 1 ? " was" : "s were") + " generated.";
            }
            default:
                throw new UserError("Unknown action.");
        }
    }

    private static void checkOrder(LocalTime first, LocalTime second, String message) {
        if (!second.isAfter(first)) {
            throw new UserError(message);
        }
    }
}
