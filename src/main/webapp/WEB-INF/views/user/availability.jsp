<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="java.util.List, java.time.LocalDate, java.time.format.DateTimeFormatter, java.math.BigDecimal" %>
<%@ page import="com.sportbooking.model.Facility, com.sportbooking.model.TimeSlot, com.sportbooking.model.Equipment" %>
<%@ page import="com.sportbooking.util.HtmlUtil, com.sportbooking.util.BookingRules" %>
<%
    @SuppressWarnings("unchecked")
    List<Facility> facilities = (List<Facility>) request.getAttribute("facilities");
    @SuppressWarnings("unchecked")
    List<TimeSlot> slots = (List<TimeSlot>) request.getAttribute("slots");
    @SuppressWarnings("unchecked")
    List<Equipment> equipment = (List<Equipment>) request.getAttribute("equipment");
    Facility facility = (Facility) request.getAttribute("facility");
    LocalDate date = (LocalDate) request.getAttribute("date");
    LocalDate minDate = (LocalDate) request.getAttribute("minDate");
    LocalDate maxDate = (LocalDate) request.getAttribute("maxDate");
    String error = (String) request.getAttribute("error");
    boolean loggedIn = Boolean.TRUE.equals(request.getAttribute("loggedIn"));
    boolean isAdmin = Boolean.TRUE.equals(request.getAttribute("isAdmin"));

    DateTimeFormatter niceDate = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", java.util.Locale.ENGLISH);
    DateTimeFormatter hhmm = DateTimeFormatter.ofPattern("HH:mm", java.util.Locale.ENGLISH);
    String ctx = request.getContextPath();

    int freeCount = 0;
    if (slots != null) {
        for (TimeSlot s : slots) { if (s.isSelectable()) freeCount++; }
    }
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Check Availability &amp; Book | Campus Sports Booking</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
    <link rel="stylesheet" href="<%= ctx %>/css/header.css">
    <link rel="stylesheet" href="<%= ctx %>/css/footer.css">
    <link rel="stylesheet" href="<%= ctx %>/css/booking.css">
</head>
<body class="booking-page d-flex flex-column min-vh-100">

<% request.setAttribute("activePage", "booking"); %>
<jsp:include page="/WEB-INF/views/fragments/header.jsp"/> <!--header-->

<main class="container py-4 py-lg-5 flex-grow-1">

    <div class="d-flex flex-wrap justify-content-between align-items-end gap-3 mb-4">
      <div>
        <p class="eyebrow mb-1">Facility booking</p>
        <h1 class="h2 fw-bold mb-1">Check availability &amp; book</h1>
        <p class="text-secondary mb-0">Pick a facility and a date, then choose one or more free time slots.</p>
      </div>
      <% if (loggedIn) { %><a href="<%= ctx %>/my-bookings" class="btn btn-outline-secondary">My bookings</a><% } %>
    </div>

    <% if (error != null) { %>
        <div class="alert alert-danger" role="alert"><%= HtmlUtil.esc(error) %></div>
    <% } %>

   
    <form id="searchForm" class="card search-card mb-4" method="get" action="<%= ctx %>/availability">
        <div class="card-body row g-3 align-items-end">
            <div class="col-md-6">
                <label for="facilityId" class="form-label fw-semibold">Facility</label>
                <select id="facilityId"
                     name="facilityId"
                     class="form-select"
                     required
                     oninvalid="this.setCustomValidity('Please select a facility.')"
                     oninput="this.setCustomValidity('')">
                    <option value="">Choose a facility...</option>
                    <% if (facilities != null) {
                           for (Facility f : facilities) {
                               boolean sel = facility != null && facility.getFacilityId() == f.getFacilityId(); %>
                        <option value="<%= f.getFacilityId() %>" <%= sel ? "selected" : "" %> <%= f.isAvailable() ? "" : "disabled" %>>
                            <%= HtmlUtil.esc(f.getName()) %> - RM <%= HtmlUtil.money(f.getRatePerHour()) %>/hr<%= f.isAvailable() ? "" : " (unavailable)" %>
                        </option>
                    <%     }
                       } %>
                </select>
            </div>
            <div class="col-sm-7 col-md-3">
                <label for="date" class="form-label fw-semibold">Date</label>
                <input id="date" name="date" type="date" class="form-control" required
                       value="<%= date %>" min="<%= minDate %>" max="<%= maxDate %>">
            </div>
            <div class="col-sm-5 col-md-3 d-grid">
                <button type="submit" class="btn btn-brand">Check availability</button>
            </div>
        </div>
    </form>

<% if (facility == null) { %>

    <div class="empty-state text-center text-secondary py-5">
        <p class="mb-0">Select a facility to see its time slots.</p>
    </div>

<% } else if (!facility.isAvailable()) { %>

    <div class="alert alert-warning">
        <strong><%= HtmlUtil.esc(facility.getName()) %></strong> is currently unavailable (for example, closed for maintenance).
        Please choose another facility.
    </div>

<% } else { %>

   
    <form id="bookingForm" method="post" action="<%= ctx %>/book" novalidate
          data-facility="<%= HtmlUtil.esc(facility.getName()) %>"
          data-date="<%= HtmlUtil.esc(date.format(niceDate)) %>">
        <input type="hidden" name="facilityId" value="<%= facility.getFacilityId() %>">
        <input type="hidden" name="date" value="<%= date %>">

        <div class="row g-4">
            <div class="col-lg-8">

                <section class="card mb-4">
                    <div class="card-body">
                        <div class="d-flex flex-wrap justify-content-between align-items-start gap-2 mb-3">
                            <div>
                                <h2 class="h5 fw-bold mb-1"><%= HtmlUtil.esc(facility.getName()) %></h2>
                                <p class="text-secondary small mb-0">
                                    <%= HtmlUtil.esc(facility.getLocation()) %> &middot;
                                    Open <%= facility.getOpenTime().format(hhmm) %>-<%= facility.getCloseTime().format(hhmm) %> &middot;
                                    Up to <%= facility.getCapacity() %> people &middot;
                                    RM <%= HtmlUtil.money(facility.getRatePerHour()) %> per hour
                                </p>
                            </div>
                            <span class="badge free-count"><%= freeCount %> slot<%= freeCount == 1 ? "" : "s" %> free</span>
                        </div>

                        <p class="fw-semibold mb-2"><%= date.format(niceDate) %></p>

                        <ul class="legend list-inline small text-secondary mb-3">
                            <li class="list-inline-item"><span class="dot dot-free"></span>Available</li>
                            <li class="list-inline-item"><span class="dot dot-selected"></span>Selected</li>
                            <li class="list-inline-item"><span class="dot dot-booked"></span>Booked / reserved</li>
                            <li class="list-inline-item"><span class="dot dot-closed"></span>Closed / passed</li>
                        </ul>

                        <% if (slots == null || slots.isEmpty()) { %>
                            <p class="text-secondary mb-0">No time slots have been set up for this facility yet.</p>
                        <% } else { %>
                            <div class="slot-grid" role="group" aria-label="Time slots">
                            <% for (TimeSlot s : slots) {
                                   String state = s.isBooked() ? "booked"
                                                : (!"available".equals(s.getStatus()) || s.isPast()) ? "closed"
                                                : "free";
                                   String note = s.isBooked() ? "Booked"
                                               : !"available".equals(s.getStatus()) ? "Closed"
                                               : s.isPast() ? "Passed"
                                               : "RM " + HtmlUtil.money(facility.getRatePerHour().multiply(s.getHours()));
                                   String inputId = "slot" + s.getSlotId(); %>
                                <div class="slot slot-<%= state %>">
                                    <input type="checkbox" class="slot-input" id="<%= inputId %>"
                                           name="slotId" value="<%= s.getSlotId() %>"
                                           data-label="<%= HtmlUtil.esc(s.getLabel()) %>"
                                           data-price="<%= HtmlUtil.money(facility.getRatePerHour().multiply(s.getHours())) %>"
                                           <%= s.isSelectable() ? "" : "disabled" %>>
                                    <label for="<%= inputId %>">
                                        <span class="slot-time"><%= HtmlUtil.esc(s.getLabel()) %></span>
                                        <span class="slot-note"><%= HtmlUtil.esc(note) %></span>
                                    </label>
                                </div>
                            <% } %>
                            </div>
                        <% } %>
                    </div>
                </section>

                <section class="card">
                    <div class="card-body">
                        <h2 class="h5 fw-bold mb-1">Equipment rental <span class="fw-normal text-secondary small">(optional)</span></h2>
                        <p class="text-secondary small mb-3">Fees are charged once per booking.</p>
                        <% if (equipment == null || equipment.isEmpty()) { %>
                            <p class="text-secondary mb-0">No equipment to rent for this facility.</p>
                        <% } else { %>
                            <ul class="list-unstyled equipment-list mb-0">
                            <% for (Equipment e : equipment) { %>
                                <li class="equipment-row">
                                    <div class="me-3">
                                        <div class="fw-semibold"><%= HtmlUtil.esc(e.getName()) %></div>
                                        <div class="small text-secondary">RM <%= HtmlUtil.money(e.getUnitFee()) %> each
                                            <%= e.getDescription() != null ? "&middot; " + HtmlUtil.esc(e.getDescription()) : "" %></div>
                                    </div>
                                    <div class="qty-control">
                                        <button type="button" class="btn btn-outline-secondary btn-sm qty-btn" data-step="-1"
                                                aria-label="Fewer <%= HtmlUtil.esc(e.getName()) %>">&minus;</button>
                                        <input type="number" class="form-control form-control-sm qty-input"
                                               name="qty_<%= e.getEquipmentId() %>" value="0" min="0" max="10" step="1"
                                               inputmode="numeric" aria-label="Quantity of <%= HtmlUtil.esc(e.getName()) %>"
                                               data-name="<%= HtmlUtil.esc(e.getName()) %>" data-fee="<%= HtmlUtil.money(e.getUnitFee()) %>">
                                        <button type="button" class="btn btn-outline-secondary btn-sm qty-btn" data-step="1"
                                                aria-label="More <%= HtmlUtil.esc(e.getName()) %>">+</button>
                                    </div>
                                </li>
                            <% } %>
                            </ul>
                        <% } %>
                    </div>
                </section>
            </div>

        
            <div class="col-lg-4">
                <aside class="card summary-card">
                    <div class="card-body">
                        <h2 class="h5 fw-bold mb-3">Your booking</h2>
                        <dl class="summary-list mb-3">
                            <dt>Facility</dt><dd><%= HtmlUtil.esc(facility.getName()) %></dd>
                            <dt>Date</dt><dd><%= date.format(niceDate) %></dd>
                            <dt>Time</dt><dd id="summarySlots" class="text-secondary">No slot selected</dd>
                            <dt>Equipment</dt><dd id="summaryEquipment" class="text-secondary">None</dd>
                        </dl>
                        <div class="total-row">
                            <span>Total</span>
                            <span class="total-amount">RM <span id="summaryTotal">0.00</span></span>
                        </div>

                        <p id="formError" class="text-danger small mt-3 mb-0" role="alert" hidden></p>

                        <% if (isAdmin) { %>
                            <div class="alert alert-secondary small mt-3 mb-0">Admin accounts cannot make bookings.</div>
                        <% } else if (!loggedIn) { %>
                            <div class="alert alert-info small mt-3 mb-2">
                                You can check availability without an account, but you need to
                                <a href="<%= ctx %>/login" class="alert-link">log in</a> to book.
                            </div>
                            <a href="<%= ctx %>/login" class="btn btn-brand w-100">Log in to book</a>
                        <% } else { %>
                            <button id="bookBtn" type="submit" class="btn btn-brand w-100 mt-3" disabled>Reserve &amp; continue to payment</button>
                        <% } %>
                        <ul class="small text-secondary mt-3 mb-0 ps-3 policy-list">
                            <li>Your slots are held for <%= BookingRules.PAYMENT_WINDOW_HOURS %> hours (or until the session starts). Unpaid bookings are cancelled automatically.</li>
                            <li>Paid bookings can be cancelled up to <%= BookingRules.CANCEL_DEADLINE_HOURS %> hours before they start.</li>
                        </ul>
                    </div>
                </aside>
            </div>
        </div>
    </form>

<% } %>
</main>

<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
<script src="<%= ctx %>/js/booking.js"></script>
<jsp:include page="/WEB-INF/views/fragments/footer.jsp"/> <!--footer-->
</body>
</html>
