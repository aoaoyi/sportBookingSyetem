package com.sportbooking.servlet.pub;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.time.LocalDate;

import com.sportbooking.dao.AnnouncementDAO;
import com.sportbooking.dao.FacilityDAO;
import com.sportbooking.entity.Announcement;
import com.sportbooking.entity.Facility;

@WebServlet(urlPatterns = {"", "/home"})
public class HomeServlet extends HttpServlet {
	private static final long serialVersionUID=1L;
	private final FacilityDAO facilityDAO=new FacilityDAO();
	private final AnnouncementDAO announcementDAO=new AnnouncementDAO();
	
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        try {
            List<Facility> facilities=facilityDAO.findAll();
            List<Announcement> announcements=announcementDAO.findActive(LocalDate.now());
            
            request.setAttribute("facilities", facilities);
            request.setAttribute("announcements", announcements);
            request.setAttribute("activePage", "home");
            request.getRequestDispatcher("/WEB-INF/views/pub/home.jsp").forward(request, response);
        } catch (RuntimeException e) {
            log("Could not load homepage facilities", e);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Homepage is temporarily unavailable.");
        }
    }
}
