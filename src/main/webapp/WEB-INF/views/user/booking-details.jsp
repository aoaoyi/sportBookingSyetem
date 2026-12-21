<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="java.time.LocalDateTime, java.time.format.DateTimeFormatter" %>
<%@ page import="com.sportbooking.model.Booking, com.sportbooking.model.TimeSlot, com.sportbooking.model.BookedEquipment" %>
<%@ page import="com.sportbooking.util.HtmlUtil, com.sportbooking.util.BookingRules" %>
<%
    Booking booking = (Booking) request.getAttribute("booking");
    LocalDateTime now = (LocalDateTime) request.getAttribute("now");
    String error = (String) request.getAttribute("bookingError");
    String message = (String) request.getAttribute("bookingMessage");
    DateTimeFormatter niceDate = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", java.util.Locale.ENGLISH);
    DateTimeFormatter dateTime = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", java.util.Locale.ENGLISH);
    String ctx = request.getContextPath();
    String status = booking.getStatus();

    String icon, title, subtitle;
    if (booking.isPending()) {
        icon = "&#9203;"; title = "Awaiting payment";
        subtitle = "Your slots are held for you. Pay before " + booking.getPaymentDeadline().format(dateTime)
                 + " or the booking will be cancelled automatically.";
    } else if (booking.isConfirmed()) {
        icon = "&#10003;"; title = "Booking confirmed";
        subtitle = "Payment received. Show this reference at the sports office if you are asked.";
    } else if (BookingRules.COMPLETED.equals(status)) {
        icon = "&#10003;"; title = "Booking completed";
        subtitle = "This session has finished. Thank you for using the facility.";
    } else {
        icon = "&#10005;"; title = "Booking cancelled";
        subtitle = "This booking was cancelled. The time slots are free for others again.";
    }
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Booking <%= HtmlUtil.esc(booking.getReference()) %> | Campus Sports Booking</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
    <link rel="stylesheet" href="<%= ctx %>/css/header.css">
    <link rel="stylesheet" href="<%= ctx %>/css/footer.css">
    <link rel="stylesheet" href="<%= ctx %>/css/booking.css">
</head>
<body class="booking-page d-flex flex-column min-vh-100">

<% request.setAttribute("activePage", "booking"); %>
<jsp:include page="/WEB-INF/views/fragments/header.jsp"/> <!--header-->

<main class="container py-4 py-lg-5 flex-grow-1">
    <div class="row justify-content-center">
        <div class="col-lg-7">

            <nav class="mb-3 small">
                <a href="<%= ctx %>/my-bookings" class="link-brand">&larr; My bookings</a>
            </nav>

            <% if (error != null) { %><div class="alert alert-danger" role="alert"><%= HtmlUtil.esc(error) %></div><% } %>
            <% if (message != null) { %><div class="alert alert-success" role="status"><%= HtmlUtil.esc(message) %></div><% } %>

            <section class="card confirm-card">
                <div class="card-body p-4 p-md-5">
                    <div class="status-icon status-icon-<%= HtmlUtil.esc(status.toLowerCase()) %>" aria-hidden="true"><%= icon %></div>
                    <h1 class="h3 fw-bold text-center mb-1"><%= title %></h1>
                    <p class="text-center text-secondary mb-4"><%= HtmlUtil.esc(subtitle) %></p>

                    <div class="reference-box text-center mb-4">
                        <div class="small text-secondary">Booking reference</div>
                        <div class="reference"><%= HtmlUtil.esc(booking.getReference()) %></div>
                        <span class="badge status-<%= HtmlUtil.esc(status.toLowerCase()) %>"><%= HtmlUtil.esc(booking.getStatusLabel()) %></span>
                    </div>

                    <dl class="summary-list mb-4">
                        <dt>Facility</dt>
                        <dd><%= HtmlUtil.esc(booking.getFacilityName()) %>
                            <div class="small text-secondary"><%= HtmlUtil.esc(booking.getFacilityLocation()) %></div></dd>
                        <dt>Date</dt>
                        <dd><%= booking.getBookingDate().format(niceDate) %></dd>
                        <dt>Time</dt>
                        <dd>
                            <% for (TimeSlot s : booking.getSlots()) { %>
                                <div><%= HtmlUtil.esc(s.getLabel()) %></div>
                            <% } %>
                        </dd>
                        <dt>Equipment</dt>
                        <dd>
                            <% if (booking.getEquipment().isEmpty()) { %>
                                <span class="text-secondary">None</span>
                            <% } else {
                                   for (BookedEquipment be : booking.getEquipment()) { %>
                                <div><%= HtmlUtil.esc(be.getName()) %> &times; <%= be.getQuantity() %>
                                    <span class="text-secondary small">(RM <%= HtmlUtil.money(be.getSubtotal()) %>)</span></div>
                            <%     }
                               } %>
                        </dd>
                        <dt>Booked on</dt>
                        <dd><%= booking.getCreatedAt().format(dateTime) %></dd>
                        <% if (booking.getPaidAt() != null) { %>
                            <dt>Paid on</dt>
                            <dd><%= booking.getPaidAt().format(dateTime) %></dd>
                        <% } %>
                    </dl>

                    <div class="total-row mb-4">
                        <span><%= booking.isPending() ? "Amount to pay" : "Total fee" %></span>
                        <span class="total-amount">RM <%= HtmlUtil.money(booking.getTotalFee()) %></span>
                    </div>

                    <% if (booking.canPay(now)) { %>
                        <form method="post" action="<%= ctx %>/pay" class="mb-2"
                              data-confirm="Pay RM <%= HtmlUtil.money(booking.getTotalFee()) %> for booking <%= HtmlUtil.esc(booking.getReference()) %>?">
                            <input type="hidden" name="id" value="<%= booking.getBookingId() %>">
                            <button type="submit" class="btn btn-brand w-100 btn-lg">Pay RM <%= HtmlUtil.money(booking.getTotalFee()) %></button>
                        </form>
                        <p class="small text-secondary text-center mb-4">Demo payment: no real money is charged.</p>
                    <% } %>

                    <% if (booking.canCancel(now)) { %>
                        <form method="post" action="<%= ctx %>/cancel-booking"
                              data-confirm="Cancel booking <%= HtmlUtil.esc(booking.getReference()) %>? This cannot be undone.">
                            <input type="hidden" name="id" value="<%= booking.getBookingId() %>">
                            <input type="hidden" name="from" value="details">
                            <button type="submit" class="btn btn-outline-danger w-100">Cancel booking</button>
                        </form>
                        <% if (booking.isConfirmed()) { %>
                            <p class="small text-secondary text-center mt-2 mb-0">
                                Free cancellation until <%= booking.getCancelDeadline().format(dateTime) %>
                                (<%= BookingRules.CANCEL_DEADLINE_HOURS %> hours before the start).
                            </p>
                        <% } %>
                    <% } else if (booking.isConfirmed()) { %>
                        <p class="small text-secondary text-center mb-0">
                            This booking can no longer be cancelled: cancellations close
                            <%= BookingRules.CANCEL_DEADLINE_HOURS %> hours before the start.
                        </p>
                    <% } %>

                    <div class="text-center mt-4">
                        <a href="<%= ctx %>/availability" class="link-brand small">Book another slot</a>
                    </div>
                </div>
            </section>
        </div>
    </div>
</main>

<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
<script src="<%= ctx %>/js/booking.js"></script>
<jsp:include page="/WEB-INF/views/fragments/footer.jsp"/> <!--footer-->
</body>
</html>
