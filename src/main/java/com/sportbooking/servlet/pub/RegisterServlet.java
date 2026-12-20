package com.sportbooking.servlet.pub;

import java.io.IOException;

import com.sportbooking.dao.AccountDAO;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.regex.Pattern;


@WebServlet("/register")
public class RegisterServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private final AccountDAO accountDAO = new AccountDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {
        req.getRequestDispatcher("/WEB-INF/views/pub/register.jsp").forward(req, res);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {
    	
    	String fullName = req.getParameter("fullName");
    	String email = req.getParameter("email");
    	String phone = req.getParameter("phone");
    	String studentId = req.getParameter("studentId");
        String password = req.getParameter("password");
        String confirm = req.getParameter("confirmPassword");

        String error = validate(fullName, email, phone, studentId, password, confirm);
        if (error == null) {
            try {
                accountDAO.registerUser(fullName, email, phone, studentId, password);
                res.sendRedirect(req.getContextPath() + "/login?registered=1");
                return;
            } catch (IllegalArgumentException e) {
                error = e.getMessage();
            }
        }

        // Show the form again with the message, keeping the email (never the password)
        req.setAttribute("error", error);
        req.setAttribute("fullName", fullName);
        req.setAttribute("email", email);
        req.setAttribute("phone", phone);
        req.setAttribute("studentId", studentId);
        req.getRequestDispatcher("/WEB-INF/views/pub/register.jsp").forward(req, res);
    }

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    
    private String validate(String fullName, String email, String phone, String studentId, String password, String confirm) {
    	if (fullName == null || fullName.isBlank()) {
            return "Please enter your full name.";
        }
        if (fullName.trim().length() > 100) {
            return "Full name is too long.";
        }
    	if (email == null || email.isBlank() || !EMAIL_PATTERN.matcher(email.trim()).matches()) {
            return "Please enter a valid email address.";
        }
    	if (phone == null || !phone.trim().matches("\\+?[0-9 \\-]{10,11}")) {
    	    return "Please enter a valid phone number (digits, spaces or dashes, 10 to 11 characters).";
    	}
    	if (studentId == null || !studentId.trim().matches("[A-Za-z0-9]{7,10}")) {
    	    return "Please enter a valid student/staff ID (letters and digits, 7 to 10 characters).";
    	}
        if (password == null || password.length() < 8) {
            return "Password must be at least 8 characters.";
        }
        if (!password.equals(confirm)) {
            return "Passwords do not match.";
        }
        return null;
    }
}
