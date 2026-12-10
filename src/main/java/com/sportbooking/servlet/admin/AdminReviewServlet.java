package com.sportbooking.servlet.admin;

import com.sportbooking.dao.AdminBaseDAO.UserError;
import com.sportbooking.dao.FacilityDAO;
import com.sportbooking.dao.ReviewDAO;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;

/**
 * /admin/reviews - read all reviews (filter by facility / stars) and delete inappropriate ones.
 * Reviews cannot be edited by the admin.
 */
@WebServlet("/admin/reviews")
public class AdminReviewServlet extends AdminBaseServlet {

    private static final long serialVersionUID = 1L;

    private final ReviewDAO dao = new ReviewDAO();
    private final FacilityDAO facilityDAO = new FacilityDAO();

    @Override
    protected String view() {
        return "/WEB-INF/views/admin/reviews.jsp";
    }

    @Override
    protected void loadPage(HttpServletRequest request) {
        Integer facilityId = number(text(request, "facilityId"), 1, Integer.MAX_VALUE);
        Integer rating = number(text(request, "rating"), 1, 5);
        request.setAttribute("reviews", dao.find(facilityId, rating));
        request.setAttribute("averages", dao.averages());
        request.setAttribute("facilities", facilityDAO.findAll());
        request.setAttribute("fFacilityId", facilityId);
        request.setAttribute("fRating", rating);
    }

    /** Back to the same filtered list. */
    @Override
    protected String afterPost(HttpServletRequest request) {
        String back = text(request, "back");
        if (back != null && back.matches("[A-Za-z0-9=&]{0,100}")) {
            return request.getServletPath() + "?" + back;
        }
        return request.getServletPath();
    }

    @Override
    protected String handle(String action, HttpServletRequest request) {
        if ("delete".equals(action)) {
            dao.delete(id(request, "id"));
            return "The review was deleted.";
        }
        throw new UserError("Unknown action.");
    }

    private static Integer number(String value, int min, int max) {
        if (value == null || !value.matches("\\d{1,9}")) return null;
        int v = Integer.parseInt(value);
        return v < min || v > max ? null : v;
    }
}
