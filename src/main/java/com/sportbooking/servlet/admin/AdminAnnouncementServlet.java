package com.sportbooking.servlet.admin;

import com.sportbooking.dao.AdminBaseDAO.UserError;
import com.sportbooking.dao.AnnouncementDAO;
import com.sportbooking.dao.FacilityDAO;
import com.sportbooking.entity.Announcement;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;

/** /admin/announcements - list, add, edit and delete homepage announcements. */
@WebServlet("/admin/announcements")
public class AdminAnnouncementServlet extends AdminBaseServlet {

    private static final long serialVersionUID = 1L;

    private final AnnouncementDAO dao = new AnnouncementDAO();
    private final FacilityDAO facilityDAO = new FacilityDAO();

    @Override
    protected String view() {
        return "/WEB-INF/views/admin/announcements.jsp";
    }

    @Override
    protected void loadPage(HttpServletRequest request) {
        request.setAttribute("announcements", dao.findAll());
        request.setAttribute("facilities", facilityDAO.findAll());
    }

    @Override
    protected String handle(String action, HttpServletRequest request) {
        switch (action == null ? "" : action) {
            case "add": {
                Announcement data = readForm(request);
                dao.add(data, facilityId(request), dao.resolveAdminId(loggedInAdmin(request)));
                return "Announcement \"" + data.getTitle() + "\" was published.";
            }
            case "edit": {
                Announcement data = readForm(request);
                dao.update(id(request, "id"), data, facilityId(request));
                return "Announcement \"" + data.getTitle() + "\" was updated.";
            }
            case "delete":
                dao.delete(id(request, "id"));
                return "The announcement was deleted.";
            default:
                throw new UserError("Unknown action.");
        }
    }

    private static Announcement readForm(HttpServletRequest request) {
        Announcement a = new Announcement();
        a.setTitle(required(request, "title", "Title", 150));
        a.setContent(required(request, "content", "Content", 5000));
        a.setStartDate(date(request, "startDate", "Show from"));
        a.setEndDate(date(request, "endDate", "Show until"));
        if (a.getEndDate().isBefore(a.getStartDate())) {
            throw new UserError("\"Show until\" cannot be before \"Show from\".");
        }
        return a;
    }

    /** Empty = general announcement (not about one facility). */
    private static Integer facilityId(HttpServletRequest request) {
        return text(request, "facilityId") == null ? null : id(request, "facilityId");
    }
}
