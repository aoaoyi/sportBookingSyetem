package com.sportbooking.servlet.admin;

import com.sportbooking.dao.AdminBaseDAO.UserError;
import com.sportbooking.dao.CategoryDAO;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;

/** /admin/categories - list, add, edit and delete facility categories. */
@WebServlet("/admin/categories")
public class AdminCategoryServlet extends AdminBaseServlet {

    private static final long serialVersionUID = 1L;

    private final CategoryDAO dao = new CategoryDAO();

    @Override
    protected String view() {
        return "/WEB-INF/views/admin/categories.jsp";
    }

    @Override
    protected void loadPage(HttpServletRequest request) {
        request.setAttribute("categories", dao.findAll());
        request.setAttribute("facilityCounts", dao.facilityCounts());
        request.setAttribute("equipmentCounts", dao.equipmentCounts());
    }

    @Override
    protected String handle(String action, HttpServletRequest request) {
        if ("add".equals(action) || "edit".equals(action)) {
            String name = required(request, "name", "Name", 50);
            String description = optional(request, "description", "Description", 255);
            if ("add".equals(action)) {
                dao.add(name, description);
                return "Category \"" + name + "\" was added.";
            }
            dao.update(id(request, "id"), name, description);
            return "Category \"" + name + "\" was updated.";
        }
        if ("delete".equals(action)) {
            dao.delete(id(request, "id"));
            return "The category was deleted.";
        }
        throw new UserError("Unknown action.");
    }
}
