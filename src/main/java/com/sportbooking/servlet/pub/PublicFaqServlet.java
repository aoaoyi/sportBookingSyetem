package com.sportbooking.servlet.pub;

import java.io.IOException;
import java.util.List;

import com.sportbooking.dao.PublicFaqDAO;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/faqs_public")
public class PublicFaqServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;
	 private final PublicFaqDAO PublicFaqDAO = new PublicFaqDAO();

	    @Override
	    protected void doGet(HttpServletRequest req, HttpServletResponse res)
	            throws ServletException, IOException {

	        List<String> categories = PublicFaqDAO.findCategories();

	        // Ignore unknown or blank categories instead of showing an empty page
	        String category = req.getParameter("category");
	        if (category == null || category.isBlank() || !categories.contains(category)) {
	            category = null;
	        }

	        String sort = req.getParameter("sort");
	        if (sort == null) sort = "category_asc";

	        req.setAttribute("faqs", PublicFaqDAO.find(category, sort));
	        req.setAttribute("categories", categories);
	        req.setAttribute("selectedCategory", category);
	        req.setAttribute("selectedSort", sort);
	        req.setAttribute("activePage", "faq");

	        req.getRequestDispatcher("/WEB-INF/views/pub/faqs_public.jsp").forward(req, res);
	    }
	}