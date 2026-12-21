package com.sportbooking.servlet.user;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import com.sportbooking.dao.BookingDAO;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

/**
 * Runs in the background while the website is up.
 * Every minute it cancels unpaid bookings whose payment deadline has passed
 * (so their slots become free) and marks finished bookings as Completed.
 */
@WebListener
public class BookingStatusScheduler implements ServletContextListener {

    private ScheduledExecutorService executor;

    @Override
    public void contextInitialized(ServletContextEvent event) {
        BookingDAO dao = new BookingDAO();
        executor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "booking-status-scheduler");
            t.setDaemon(true);
            return t;
        });
        executor.scheduleAtFixedRate(() -> {
            try {
                dao.refreshStatuses();
            } catch (Exception e) {
                event.getServletContext().log("Booking status refresh failed: " + e.getMessage());
            }
        }, 1, 1, TimeUnit.MINUTES);
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        if (executor != null) {
            executor.shutdownNow();
        }
    }
}
