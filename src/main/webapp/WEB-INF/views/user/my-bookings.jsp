<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="java.util.List, java.time.LocalDateTime, java.time.format.DateTimeFormatter" %>
<%@ page import="com.sportbooking.model.Booking, com.sportbooking.model.TimeSlot" %>
<%@ page import="com.sportbooking.util.HtmlUtil, com.sportbooking.util.BookingRules" %>
<%
    @SuppressWarnings("unchecked")
    List<Booking> upcoming = (List<Booking>) request.getAttribute("upcoming");
    @SuppressWarnings("unchecked")
    List<Booking> history = (List<Booking>) request.getAttribute("history");
    LocalDateTime now = (LocalDateTime) request.getAttribute("now");
    String error = (String) request.getAttribute("bookingError");
    String message = (String) request.getAttribute("bookingMessage");
    String ctx = request.getContextPath();
%>
<%!
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", java.util.Locale.ENGLISH);
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("d MMM, HH:mm", java.util.Locale.ENGLISH);
    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm", java.util.Locale.ENGLISH);

    /** One booking card. Used in both tabs. */
    private String card(Booking b, LocalDateTime now, String ctx) {
        StringBuilder h = new StringBuilder();
        String status = b.getStatus().toLowerCase();
        String time = b.getSlots().isEmpty() ? ""
                : b.getStartDateTime().format(HH_MM) + " - " + b.getEndDateTime().format(HH_MM);

        h.append("<li class=\"booking-item card\"><div class=\"card-body\">");
        h.append("<div class=\"booking-main\">");
        h.append("<div>");
        h.append("<div class=\"d-flex flex-wrap align-items-center gap-2 mb-1\">");
        h.append("<span class=\"fw-bold\">").append(HtmlUtil.esc(b.getFacilityName())).append("</span>");
        h.append("<span class=\"badge status-").append(HtmlUtil.esc(status)).append("\">")
         .append(HtmlUtil.esc(b.getStatusLabel())).append("</span>");
        h.append("</div>");
        h.append("<div class=\"text-secondary small\">").append(b.getBookingDate().format(DAY))
         .append(" &middot; ").append(time).append(" &middot; ").append(HtmlUtil.esc(b.getReference())).append("</div>");

        if (b.canPay(now)) {
            h.append("<div class=\"small text-warning-emphasis mt-1\">Pay by ")
             .append(b.getPaymentDeadline().format(DATE_TIME)).append(" or it will be cancelled automatically</div>");
        } else if (b.isConfirmed() && b.canCancel(now)) {
            h.append("<div class=\"small text-secondary mt-1\">Free cancellation until ")
             .append(b.getCancelDeadline().format(DATE_TIME)).append("</div>");
        } else if (b.isConfirmed()) {
            h.append("<div class=\"small text-secondary mt-1\">Cancellation closed (less than ")
             .append(BookingRules.CANCEL_DEADLINE_HOURS).append(" hours before start)</div>");
        }
        h.append("</div>");

        h.append("<div class=\"booking-side\">");
        h.append("<div class=\"booking-fee\">RM ").append(HtmlUtil.money(b.getTotalFee())).append("</div>");
        h.append("<div class=\"booking-actions\">");
        if (b.canPay(now)) {
            h.append("<a class=\"btn btn-brand btn-sm\" href=\"").append(ctx)
             .append("/booking-details?id=").append(b.getBookingId()).append("\">Pay now</a>");
        } else {
            h.append("<a class=\"btn btn-outline-secondary btn-sm\" href=\"").append(ctx)
             .append("/booking-details?id=").append(b.getBookingId()).append("\">Details</a>");
        }
        if (b.canCancel(now)) {
            h.append("<form method=\"post\" action=\"").append(ctx).append("/cancel-booking\" ")
             .append("data-confirm=\"Cancel booking ").append(HtmlUtil.esc(b.getReference()))
             .append("? This cannot be undone.\">")
             .append("<input type=\"hidden\" name=\"id\" value=\"").append(b.getBookingId()).append("\">")
             .append("<button type=\"submit\" class=\"btn btn-outline-danger btn-sm\">Cancel</button></form>");
        }
        h.append("</div></div>");
        h.append("</div></div></li>");
        return h.toString();
    }
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>My Bookings | Campus Sports Booking</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
    <link rel="stylesheet" href="<%= ctx %>/css/header.css">
    <link rel="stylesheet" href="<%= ctx %>/css/footer.css">
    <link rel="stylesheet" href="<%= ctx %>/css/booking.css">
</head>
<body class="booking-page d-flex flex-column min-vh-100">

<% request.setAttribute("activePage", "mybookings"); %>
<jsp:include page="/WEB-INF/views/fragments/header.jsp"/> <!--header-->

<main class="container py-4 py-lg-5 flex-grow-1">
    <div class="row justify-content-center">
        <div class="col-lg-9">

            <div class="d-flex flex-wrap justify-content-between align-items-end gap-3 mb-4">
                <div>
                    <p class="eyebrow mb-1">Your account</p>
                    <h1 class="h2 fw-bold mb-0">My bookings</h1>
                </div>
                <a href="<%= ctx %>/availability" class="btn btn-brand">Book a facility</a>
            </div>

            <% if (error != null) { %><div class="alert alert-danger" role="alert"><%= HtmlUtil.esc(error) %></div><% } %>
            <% if (message != null) { %><div class="alert alert-success" role="status"><%= HtmlUtil.esc(message) %></div><% } %>

            <ul class="nav nav-tabs booking-tabs mb-3" role="tablist">
                <li class="nav-item" role="presentation">
                    <button class="nav-link active" data-bs-toggle="tab" data-bs-target="#tab-upcoming" type="button" role="tab">
                        Upcoming <span class="badge rounded-pill text-bg-light"><%= upcoming.size() %></span>
                    </button>
                </li>
                <li class="nav-item" role="presentation">
                    <button class="nav-link" data-bs-toggle="tab" data-bs-target="#tab-history" type="button" role="tab">
                        History <span class="badge rounded-pill text-bg-light"><%= history.size() %></span>
                    </button>
                </li>
            </ul>

            <div class="tab-content">
                <div class="tab-pane fade show active" id="tab-upcoming" role="tabpanel">
                    <% if (upcoming.isEmpty()) { %>
                        <div class="empty-state text-center text-secondary py-5">
                            <p class="mb-2">You have no upcoming bookings.</p>
                            <a href="<%= ctx %>/availability" class="link-brand">Find a free slot</a>
                        </div>
                    <% } else { %>
                        <ul class="list-unstyled booking-list">
                            <% for (Booking b : upcoming) { %><%= card(b, now, ctx) %><% } %>
                        </ul>
                    <% } %>
                </div>
                <div class="tab-pane fade" id="tab-history" role="tabpanel">
                    <% if (history.isEmpty()) { %>
                        <div class="empty-state text-center text-secondary py-5">
                            <p class="mb-0">No past or cancelled bookings yet.</p>
                        </div>
                    <% } else { %>
                        <ul class="list-unstyled booking-list">
                            <% for (Booking b : history) { %><%= card(b, now, ctx) %><% } %>
                        </ul>
                    <% } %>
                </div>
            </div>

            <p class="small text-secondary mt-4 mb-0">
                Unpaid bookings are cancelled automatically after <%= BookingRules.PAYMENT_WINDOW_HOURS %> hours.
                Paid bookings can be cancelled up to <%= BookingRules.CANCEL_DEADLINE_HOURS %> hours before they start.
            </p>
        </div>
    </div>
</main>

<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
<script src="<%= ctx %>/js/booking.js"></script>
<jsp:include page="/WEB-INF/views/fragments/footer.jsp"/> <!--footer-->
</body>
</html>
