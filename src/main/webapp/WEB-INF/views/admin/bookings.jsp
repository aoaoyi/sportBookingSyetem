<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="java.util.List, java.util.Locale, java.time.LocalDateTime, java.time.LocalTime, java.time.LocalDate, java.time.format.DateTimeFormatter" %>
<%@ page import="com.sportbooking.entity.Booking, com.sportbooking.entity.BookingEquipment, com.sportbooking.entity.TimeSlot" %>
<%@ page import="com.sportbooking.entity.Facility, com.sportbooking.entity.User" %>
<%@ page import="com.sportbooking.dao.AdminBookingDAO, com.sportbooking.util.HtmlUtil, com.sportbooking.util.BookingRules" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="activePage" value="bookings" scope="request"/>
<%
    String ctx = request.getContextPath();
    String message = (String) request.getAttribute("adminMessage");
    String error = (String) request.getAttribute("adminError");
    @SuppressWarnings("unchecked")
    List<Booking> bookings = (List<Booking>) request.getAttribute("bookings");
    @SuppressWarnings("unchecked")
    List<Facility> facilities = (List<Facility>) request.getAttribute("facilities");
    Integer fFacilityId = (Integer) request.getAttribute("fFacilityId");
    String fStatus = (String) request.getAttribute("fStatus");
    LocalDate fFrom = (LocalDate) request.getAttribute("fFrom");
    LocalDate fTo = (LocalDate) request.getAttribute("fTo");
    String fQ = (String) request.getAttribute("fQ");

    // current filters, so that after changing a status we come back to the same list
    String back = request.getQueryString() == null ? "" : request.getQueryString();

    // Locale.ENGLISH: always "Thu, 10 Dec 2026", even if the computer is set to Chinese
    DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH);
    DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH);
    LocalDateTime now = LocalDateTime.now();
    String[] filterStatuses = { BookingRules.PENDING, BookingRules.CONFIRMED, BookingRules.COMPLETED, BookingRules.CANCELLED };
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Manage Bookings | Campus Sports Booking</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
    <link rel="stylesheet" href="<%= ctx %>/css/booking.css">
    <link rel="stylesheet" href="<%= ctx %>/css/admin.css">
    <link rel="stylesheet" href="<%= ctx %>/css/header.css">
</head>
<body class="booking-page">

<jsp:include page="/WEB-INF/views/fragments/headerAdmin.jsp"/> <!--admin header-->

<main class="container-xl py-4 py-lg-5">

    <div class="admin-header">
        <div>
            <p class="eyebrow mb-1">Administration</p>
            <h1 class="h2 fw-bold mb-0">Manage Bookings</h1>
        </div>
    </div>

    <% if (message != null) { %><div class="alert alert-success" role="status"><%= HtmlUtil.esc(message) %></div><% } %>
    <% if (error != null) { %><div class="alert alert-danger" role="alert"><%= HtmlUtil.esc(error) %></div><% } %>

    <!-- filters (GET, so the filtered list can be bookmarked / refreshed) -->
    <form method="get" action="<%= ctx %>/admin/bookings" class="card mb-3">
        <div class="card-body">
            <div class="row g-2 align-items-end">
                <div class="col-md-6 col-lg-2">
                    <label for="b-facility" class="form-label small fw-semibold">Facility</label>
                    <select id="b-facility" name="facilityId" class="form-select">
                        <option value="">All facilities</option>
                        <% if (facilities != null) for (Facility f : facilities) { %>
                            <option value="<%= f.getFacilityId() %>" <%= f.getFacilityId().equals(fFacilityId) ? "selected" : "" %>>
                                <%= HtmlUtil.esc(f.getName()) %>
                            </option>
                        <% } %>
                    </select>
                </div>
                <div class="col-md-6 col-lg-2">
                    <label for="b-status" class="form-label small fw-semibold">Status</label>
                    <select id="b-status" name="status" class="form-select">
                        <option value="">All statuses</option>
                        <% for (String st : filterStatuses) { %>
                            <option value="<%= st %>" <%= st.equals(fStatus) ? "selected" : "" %>><%= BookingRules.label(st) %></option>
                        <% } %>
                    </select>
                </div>
                <div class="col-6 col-lg-2">
                    <label for="b-from" class="form-label small fw-semibold">Date from</label>
                    <input type="date" id="b-from" name="from" class="form-control" value="<%= fFrom == null ? "" : fFrom %>">
                </div>
                <div class="col-6 col-lg-2">
                    <label for="b-to" class="form-label small fw-semibold">Date to</label>
                    <input type="date" id="b-to" name="to" class="form-control" value="<%= fTo == null ? "" : fTo %>">
                </div>
                <div class="col-md-8 col-lg-2">
                    <label for="b-q" class="form-label small fw-semibold">User or booking no.</label>
                    <input type="search" id="b-q" name="q" class="form-control" maxlength="100"
                           placeholder="Name, email, ID, BK..." value="<%= HtmlUtil.esc(fQ) %>">
                </div>
                <div class="col-md-4 col-lg-2 d-flex gap-2">
                    <button type="submit" class="btn btn-brand flex-fill">Filter</button>
                    <a href="<%= ctx %>/admin/bookings" class="btn btn-outline-secondary flex-fill">Clear</a>
                </div>
            </div>
        </div>
    </form>

    <% if (bookings != null) { %>
    <p class="text-secondary small mb-2">
        <%= bookings.size() %> booking<%= bookings.size() == 1 ? "" : "s" %>
        <%= bookings.size() >= AdminBookingDAO.MAX_ROWS ? "(showing the first " + AdminBookingDAO.MAX_ROWS + " - use the filters to narrow down)" : "" %>
    </p>
    <div class="card">
        <% if (bookings.isEmpty()) { %>
            <div class="card-body text-center text-secondary py-5">No bookings match these filters.</div>
        <% } else { %>
        <div class="table-responsive">
            <table class="table admin-table">
                <thead>
                    <tr>
                        <th scope="col">Booking</th>
                        <th scope="col">User</th>
                        <th scope="col">Facility</th>
                        <th scope="col">Date &amp; time</th>
                        <th scope="col">Equipment</th>
                        <th scope="col" class="text-end">Total fee</th>
                        <th scope="col">Booked at</th>
                        <th scope="col">Status</th>
                        <th scope="col">Change status</th>
                    </tr>
                </thead>
                <tbody>
                <% for (Booking b : bookings) {
                       User u = b.getUser();
                       // time range of the booked slots (slots are sorted by start time)
                       String time = "-";
                       if (!b.getSlots().isEmpty()) {
                           LocalTime start = b.getSlots().get(0).getStartTime();
                           LocalTime end = b.getSlots().get(0).getEndTime();
                           for (TimeSlot t : b.getSlots()) {
                               if (t.getEndTime().isAfter(end)) end = t.getEndTime();
                           }
                           time = start + " - " + end;
                       }
                       String st = b.getStatus();
                       List<String> next = AdminBookingDAO.allowedNext(b, now); %>
                    <tr>
                        <td class="fw-semibold text-nowrap"><%= AdminBookingDAO.reference(b.getBookingId()) %></td>
                        <td>
                            <div class="fw-semibold"><%= HtmlUtil.esc(u.getFullName()) %></div>
                            <div class="text-secondary small"><%= HtmlUtil.esc(u.getStudentId()) %></div>
                            <div class="text-secondary small"><%= HtmlUtil.esc(u.getEmail()) %></div>
                            <div class="text-secondary small"><%= HtmlUtil.esc(u.getPhone()) %></div>
                        </td>
                        <td><%= HtmlUtil.esc(b.getFacility().getName()) %></td>
                        <td class="text-nowrap">
                            <div><%= b.getBookingDate().format(DAY) %></div>
                            <div class="text-secondary small"><%= time %> (<%= b.getSlots().size() %> slot<%= b.getSlots().size() == 1 ? "" : "s" %>)</div>
                        </td>
                        <td class="small">
                            <% if (b.getEquipment().isEmpty()) { %>
                                <span class="text-secondary">-</span>
                            <% } else { for (BookingEquipment be : b.getEquipment()) { %>
                                <div><%= HtmlUtil.esc(be.getEquipment().getName()) %> &times; <%= be.getQuantity() %></div>
                            <% } } %>
                        </td>
                        <td class="text-end text-nowrap fw-semibold">RM <%= HtmlUtil.money(b.getTotalFee()) %></td>
                        <td class="small text-nowrap">
                            <div><%= b.getCreatedAt().format(STAMP) %></div>
                            <% if (b.getPaidAt() != null) { %>
                                <div class="text-secondary">Paid <%= b.getPaidAt().format(STAMP) %></div>
                            <% } else { %>
                                <div class="text-secondary">Not paid</div>
                            <% } %>
                        </td>
                        <td><span class="badge status-<%= st.toLowerCase() %>"><%= HtmlUtil.esc(BookingRules.label(st)) %></span></td>
                        <td>
                            <% if (next.isEmpty()) { %>
                                <span class="text-secondary" title="This booking can no longer be changed">&mdash;</span>
                            <% } else { %>
                            <form method="post" action="<%= ctx %>/admin/bookings" class="d-flex gap-1"
                                  data-confirm="Change the status of <%= AdminBookingDAO.reference(b.getBookingId()) %>?">
                                <input type="hidden" name="action" value="status">
                                <input type="hidden" name="id" value="<%= b.getBookingId() %>">
                                <input type="hidden" name="back" value="<%= HtmlUtil.esc(back) %>">
                                <label class="visually-hidden" for="st-<%= b.getBookingId() %>">New status</label>
                                <select id="st-<%= b.getBookingId() %>" name="status" class="form-select form-select-sm" style="min-width: 8rem">
                                    <% for (String option : next) { %>
                                        <option value="<%= option %>"><%= HtmlUtil.esc(BookingRules.label(option)) %></option>
                                    <% } %>
                                </select>
                                <button type="submit" class="btn btn-brand btn-sm">Update</button>
                            </form>
                            <% } %>
                        </td>
                    </tr>
                <% } %>
                </tbody>
            </table>
        </div>
        <% } %>
    </div>
    <p class="text-secondary small mt-2">
        Unpaid bookings are cancelled automatically after <%= BookingRules.PAYMENT_WINDOW_HOURS %> hours, and finished
        bookings become Completed. Only the allowed next statuses are offered: a cancelled booking can be restored
        (confirmed, or awaiting payment with a new payment window) before it starts if its slot is still free,
        and a completed booking is final.
    </p>
    <% } %>
</main>

<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
<script src="<%= ctx %>/js/admin.js"></script>
</body>
</html>
