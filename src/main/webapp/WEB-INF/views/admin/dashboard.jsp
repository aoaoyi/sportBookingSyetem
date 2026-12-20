<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="java.util.List, java.time.Month, java.time.format.TextStyle, java.util.Locale" %>
<%@ page import="com.sportbooking.util.HtmlUtil" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="activePage" value="dashboard" scope="request"/>
<%
    String ctx = request.getContextPath();
    String error = (String) request.getAttribute("adminError");
    String chartJson = (String) request.getAttribute("chartJson");
    @SuppressWarnings("unchecked")
    List<Integer> years = (List<Integer>) request.getAttribute("years");
    Integer year = (Integer) request.getAttribute("year");
    Integer month = (Integer) request.getAttribute("month");

    // the 8 management pages: { link, icon, title, description }
    String[][] tiles = {
        { "/admin/announcements", "bi-megaphone",       "Announcements", "Closures, events and notices on the homepage" },
        { "/admin/bookings",      "bi-calendar-check",  "Bookings",      "View all bookings and update their status" },
        { "/admin/faqs",          "bi-question-circle", "FAQ",           "Questions and answers on the FAQ page" },
        { "/admin/reviews",       "bi-star",            "Reviews",       "Ratings and comments from users" },
        { "/admin/facilities",    "bi-building",        "Facilities",    "Courts, pool and gym, maintenance status" },
        { "/admin/equipment",     "bi-bag",             "Equipment",     "Rental items such as rackets and balls" },
        { "/admin/categories",    "bi-tags",            "Categories",    "Racket sports, team sports, fitness ..." },
        { "/admin/timeslots",     "bi-clock",           "Time Slots",    "Opening hours and bookable slots" }
    };
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Admin Dashboard | Campus Sports Booking</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
    <link href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.3/font/bootstrap-icons.min.css" rel="stylesheet">
    <link rel="stylesheet" href="<%= ctx %>/css/booking.css">
    <link rel="stylesheet" href="<%= ctx %>/css/admin.css">
    <link rel="stylesheet" href="<%= ctx %>/css/header.css">
</head>
<body class="booking-page">

<jsp:include page="/WEB-INF/views/fragments/headerAdmin.jsp"/> <!--admin header-->

<main class="container py-4 py-lg-5">

    <div class="mb-4">
        <p class="eyebrow mb-1">Administration</p>
        <h1 class="h2 fw-bold mb-0">Admin Dashboard</h1>
    </div>

    <% if (error != null) { %>
        <div class="alert alert-danger" role="alert"><%= HtmlUtil.esc(error) %></div>
    <% } %>

    <!-- ===================== usage statistics ===================== -->
    <% if (chartJson != null) { %>
    <section class="card mb-4" aria-labelledby="usage-title">
        <div class="card-body p-3 p-lg-4">
            <h2 id="usage-title" class="h5 fw-bold mb-3">Facility Usage</h2>

            <div class="chart-controls mb-3">
                <!-- chart type -->
                <button type="button" id="btn-compare" class="btn btn-brand">
                    <i class="bi bi-bar-chart" aria-hidden="true"></i> Monthly Comparison
                </button>

                <div class="dropdown">
                    <button type="button" id="btn-single" class="btn btn-outline-brand dropdown-toggle"
                            data-bs-toggle="dropdown" aria-expanded="false">
                        <i class="bi bi-graph-up" aria-hidden="true"></i>
                        <span id="btn-single-label">Single Facility</span>
                    </button>
                    <ul class="dropdown-menu" id="facility-menu">
                        <!-- filled by admin.js from the chart data -->
                    </ul>
                </div>

                <!-- month: changes the chart in the browser -->
                <label class="visually-hidden" for="month-select">Month</label>
                <select id="month-select" class="form-select chart-select">
                    <% for (Month m : Month.values()) { %>
                        <option value="<%= m.getValue() %>" <%= m.getValue() == month ? "selected" : "" %>>
                            <%= m.getDisplayName(TextStyle.FULL, Locale.ENGLISH) %>
                        </option>
                    <% } %>
                </select>

                <!-- year: reloads the page with the data of that year -->
                <form method="get" action="<%= ctx %>/admin" class="m-0">
                    <label class="visually-hidden" for="year-select">Year</label>
                    <select id="year-select" name="year" class="form-select chart-select">
                        <% for (Integer y : years) { %>
                            <option value="<%= y %>" <%= y.equals(year) ? "selected" : "" %>><%= y %></option>
                        <% } %>
                    </select>
                </form>
            </div>

            <p id="chart-title" class="fw-semibold mb-2"></p>
            <div class="chart-box">
                <canvas id="usage-chart" aria-label="Facility usage chart" role="img"></canvas>
            </div>
            <p class="text-secondary small mt-2 mb-0">Cancelled bookings are not counted.</p>
        </div>
    </section>

    <!-- chart data for admin.js (JSON, not executed) -->
    <script id="chart-data" type="application/json"><%= chartJson %></script>
    <% } %>

    <!-- ===================== management pages ===================== -->
    <section aria-label="Management">
        <div class="row g-3">
            <% for (String[] t : tiles) { %>
            <div class="col-12 col-sm-6 col-lg-3">
                <a class="admin-tile card h-100" href="<%= ctx + t[0] %>">
                    <div class="card-body">
                        <span class="admin-tile-icon"><i class="bi <%= t[1] %>" aria-hidden="true"></i></span>
                        <span class="admin-tile-title">Manage <%= t[2] %></span>
                        <span class="admin-tile-text"><%= t[3] %></span>
                    </div>
                </a>
            </div>
            <% } %>
        </div>
    </section>

</main>

<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
<script src="https://cdn.jsdelivr.net/npm/chart.js@4.4.1/dist/chart.umd.min.js"></script>
<script src="<%= ctx %>/js/admin.js"></script>
</body>
</html>
