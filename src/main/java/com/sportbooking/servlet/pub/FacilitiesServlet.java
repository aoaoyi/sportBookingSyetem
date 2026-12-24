package com.sportbooking.servlet.pub;

import java.io.IOException;
import java.util.List;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import com.sportbooking.dao.CategoryDAO;
import com.sportbooking.dao.FacilityDAO;
import com.sportbooking.dao.EquipmentDAO;
import com.sportbooking.dao.ReviewDAO;
import com.sportbooking.entity.FacilityCategory;
import com.sportbooking.entity.Facility;
import com.sportbooking.entity.Equipment;
import com.sportbooking.entity.Review;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/facilities")
public class FacilitiesServlet extends HttpServlet {

    private static final long serialVersionUID=1L;

    private final CategoryDAO categoryDAO=new CategoryDAO();
    private final FacilityDAO facilityDAO=new FacilityDAO();
    private final EquipmentDAO equipmentDAO=new EquipmentDAO();
    private final ReviewDAO reviewDAO = new ReviewDAO();

    @Override
    protected void doGet(HttpServletRequest request,HttpServletResponse response) throws ServletException, IOException {
        List<FacilityCategory> categories=categoryDAO.findAll();
        List<Facility> facilities=facilityDAO.findAll();
        List<Equipment> equipmentList = equipmentDAO.findAll();
        List<Review> reviews = reviewDAO.find(null, null);

        Map<Integer, List<Equipment>> equipmentByFacility = new HashMap<>();
        Map<Integer, List<Integer>> equipmentMapping = new HashMap<>();
        Map<String, double[]> reviewAverages = reviewDAO.averages();

        equipmentMapping.put(1, List.of(1, 2));
        equipmentMapping.put(2, List.of(1, 2));
        equipmentMapping.put(3, List.of(3, 4));
        equipmentMapping.put(4, List.of(5));
        equipmentMapping.put(5, List.of(6));
        equipmentMapping.put(6, List.of(8));
        equipmentMapping.put(7, List.of(7));

        for (Facility facility : facilities) {
            List<Equipment> matchedEquipment = new ArrayList<>();
            List<Integer> equipmentIds=equipmentMapping.getOrDefault(facility.getFacilityId(), List.of());

            for (Equipment equipment : equipmentList) {
                if (equipmentIds.contains(equipment.getEquipmentId())) {
                    matchedEquipment.add(equipment);
                }
            }
            equipmentByFacility.put(facility.getFacilityId(), matchedEquipment);
        }
        
        request.setAttribute("categories", categories);
        request.setAttribute("facilities", facilities);
        request.setAttribute("equipmentByFacility", equipmentByFacility);
        request.setAttribute("reviews", reviews);
        request.setAttribute("reviewAverages", reviewAverages);

        request.setAttribute("activePage", "details");

        request.getRequestDispatcher("/WEB-INF/views/pub/facilities.jsp").forward(request, response);
    }
}