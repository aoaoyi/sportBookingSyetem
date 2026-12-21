package com.sportbooking.servlet.pub;

import java.io.IOException;

import com.sportbooking.dao.AccountDAO;
import com.sportbooking.entity.Account;
import com.sportbooking.model.Role;
import com.sportbooking.util.SessionUser;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/login")
public class LoginServlet extends HttpServlet{
	private static final long serialVersionUID = 1L;
	 private final AccountDAO accountDAO = new AccountDAO();

	    @Override
	    protected void doGet(HttpServletRequest req, HttpServletResponse res)
	            throws ServletException, IOException {
	        req.getRequestDispatcher("/WEB-INF/views/pub/login.jsp").forward(req, res);
	    }

	    @Override
	    protected void doPost(HttpServletRequest req, HttpServletResponse res)
	            throws IOException, ServletException {
	    	
	    	String email = req.getParameter("email");
	    	String password = req.getParameter("password");
	    	
	    	Account account = null;
	    	if (email != null && password != null) {
	    	    account = accountDAO.authenticate(email.trim().toLowerCase(), password);
	    	}

	        if (account == null) {
	            req.setAttribute("error", "Invalid email or password");
	            req.setAttribute("email", email);
	            req.getRequestDispatcher("/WEB-INF/views/pub/login.jsp").forward(req, res);
	            return;
	        }

	        // Prevent session fixation
	        HttpSession old = req.getSession(false);
	        if (old != null) old.invalidate();
	        HttpSession session = req.getSession(true);

	        session.setAttribute(SessionUser.ATTR_USER_ID, account.getAccountId());
	        session.setAttribute(SessionUser.ATTR_EMAIL, account.getEmail());
	        session.setAttribute(SessionUser.ATTR_ROLE, account.getRole().name());

	        String next = req.getParameter("next");
	        boolean safeNext = next != null && next.startsWith("/") && !next.startsWith("//");

	        if (account.getRole() == Role.ADMIN) {
	            // Admins always land in the admin area: their own admin link if they had one, otherwise the dashboard
	            if (!safeNext || !(next.equals("/admin") || next.startsWith("/admin/"))) {
	                next = "/admin";
	            }
	        } else if (!safeNext || next.equals("/admin") || next.startsWith("/admin/")) {
	            // Users go back to the page they wanted, or to the home page
	            next = "/home";
	        }
	        res.sendRedirect(req.getContextPath() + next);
	    }
}
