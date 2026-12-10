package com.sportbooking.servlet.admin;

import com.sportbooking.dao.AdminBaseDAO.UserError;
import com.sportbooking.dao.FaqDAO;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;

/** /admin/faqs - list, add, edit and delete FAQ questions. */
@WebServlet("/admin/faqs")
public class AdminFaqServlet extends AdminBaseServlet {

    private static final long serialVersionUID = 1L;

    private final FaqDAO dao = new FaqDAO();

    @Override
    protected String view() {
        return "/WEB-INF/views/admin/faqs.jsp";
    }

    @Override
    protected void loadPage(HttpServletRequest request) {
        request.setAttribute("faqs", dao.findAll());
        request.setAttribute("faqCategories", dao.categories());
    }

    @Override
    protected String handle(String action, HttpServletRequest request) {
        switch (action == null ? "" : action) {
            case "add":
            case "edit": {
                String question = required(request, "question", "Question", 255);
                String answer = required(request, "answer", "Answer", 5000);
                String category = required(request, "category", "Category", 50);
                if ("add".equals(action)) {
                    dao.add(question, answer, category, dao.resolveAdminId(loggedInAdmin(request)));
                    return "The question was added to the FAQ.";
                }
                dao.update(id(request, "id"), question, answer, category);
                return "The question was updated.";
            }
            case "delete":
                dao.delete(id(request, "id"));
                return "The question was deleted.";
            default:
                throw new UserError("Unknown action.");
        }
    }
}
