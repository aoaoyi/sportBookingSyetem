<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="java.util.List, java.util.Map, java.util.Locale" %>
<%@ page import="com.sportbooking.entity.Review, com.sportbooking.entity.Facility, com.sportbooking.util.HtmlUtil" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="activePage" value="reviews" scope="request"/>
<%!
    /** 4 -> four filled stars + one empty star */
    private static String stars(int rating) {
        StringBuilder sb = new StringBuilder("<span class=\"stars\" aria-label=\"" + rating + " out of 5 stars\">");
        for (int i = 1; i <= 5; i++) {
            sb.append(i <= rating ? "<i class=\"bi bi-star-fill\"></i>" : "<i class=\"bi bi-star\"></i>");
        }
        return sb.append("</span>").toString();
    }
%>
<%
    String ctx = request.getContextPath();
    String message = (String) request.getAttribute("adminMessage");
    String error = (String) request.getAttribute("adminError");
    @SuppressWarnings("unchecked")
    List<Review> reviews = (List<Review>) request.getAttribute("reviews");
    @SuppressWarnings("unchecked")
    Map<String, double[]> averages = (Map<String, double[]>) request.getAttribute("averages");
    @SuppressWarnings("unchecked")
    List<Facility> facilities = (List<Facility>) request.getAttribute("facilities");
    Integer fFacilityId = (Integer) request.getAttribute("fFacilityId");
    Integer fRating = (Integer) request.getAttribute("fRating");
    String back = request.getQueryString() == null ? "" : request.getQueryString();
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Manage Reviews | Campus Sports Booking</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
    <link href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.3/font/bootstrap-icons.min.css" rel="stylesheet">
    <link rel="stylesheet" href="<%= ctx %>/css/booking.css">
    <link rel="stylesheet" href="<%= ctx %>/css/admin.css">
    <link rel="stylesheet" href="<%= ctx %>/css/header.css">
</head>
<body class="booking-page">

<jsp:include page="/WEB-INF/views/fragments/headerAdmin.jsp"/> <!--admin header-->

<main class="container py-4 py-lg-5">

    <div class="admin-header">
        <div>
            <p class="eyebrow mb-1">Administration</p>
            <h1 class="h2 fw-bold mb-0">Manage Reviews</h1>
        </div>
    </div>

    <% if (message != null) { %><div class="alert alert-success" role="status"><%= HtmlUtil.esc(message) %></div><% } %>
    <% if (error != null) { %><div class="alert alert-danger" role="alert"><%= HtmlUtil.esc(error) %></div><% } %>

    <!-- average rating of each facility -->
    <% if (averages != null && !averages.isEmpty()) { %>
    <section class="row g-3 mb-4 rating-summary" aria-label="Average ratings">
        <% for (Map.Entry<String, double[]> e : averages.entrySet()) {
               long count = (long) e.getValue()[0];
               double avg = e.getValue()[1]; %>
        <div class="col-6 col-md-4 col-lg-3">
            <div class="card h-100">
                <div class="card-body">
                    <div class="small text-secondary text-truncate"><%= HtmlUtil.esc(e.getKey()) %></div>
                    <div class="rating-value"><%= String.format(Locale.ENGLISH, "%.1f", avg) %> <%= stars((int) Math.round(avg)) %></div>
                    <div class="small text-secondary"><%= count %> review<%= count == 1 ? "" : "s" %></div>
                </div>
            </div>
        </div>
        <% } %>
    </section>
    <% } %>

    <!-- filters -->
    <form method="get" action="<%= ctx %>/admin/reviews" class="card mb-3">
        <div class="card-body">
            <div class="row g-2 align-items-end">
                <div class="col-md-5">
                    <label for="r-facility" class="form-label small fw-semibold">Facility</label>
                    <select id="r-facility" name="facilityId" class="form-select" data-autosubmit>
                        <option value="">All facilities</option>
                        <% if (facilities != null) for (Facility f : facilities) { %>
                            <option value="<%= f.getFacilityId() %>" <%= f.getFacilityId().equals(fFacilityId) ? "selected" : "" %>>
                                <%= HtmlUtil.esc(f.getName()) %>
                            </option>
                        <% } %>
                    </select>
                </div>
                <div class="col-md-4">
                    <label for="r-rating" class="form-label small fw-semibold">Rating</label>
                    <select id="r-rating" name="rating" class="form-select" data-autosubmit>
                        <option value="">All ratings</option>
                        <% for (int r = 5; r >= 1; r--) { %>
                            <option value="<%= r %>" <%= fRating != null && fRating == r ? "selected" : "" %>><%= r %> star<%= r == 1 ? "" : "s" %></option>
                        <% } %>
                    </select>
                </div>
                <div class="col-md-3">
                    <a href="<%= ctx %>/admin/reviews" class="btn btn-outline-secondary w-100">Clear</a>
                </div>
            </div>
        </div>
    </form>

    <% if (reviews != null) { %>
    <div class="card">
        <% if (reviews.isEmpty()) { %>
            <div class="card-body text-center text-secondary py-5">No reviews match these filters.</div>
        <% } else { %>
        <div class="table-responsive">
            <table class="table admin-table">
                <thead>
                    <tr>
                        <th scope="col">Facility</th>
                        <th scope="col">User</th>
                        <th scope="col">Rating</th>
                        <th scope="col">Comment</th>
                        <th scope="col" class="text-end">Actions</th>
                    </tr>
                </thead>
                <tbody>
                <% for (Review r : reviews) { %>
                    <tr>
                        <td class="fw-semibold"><%= HtmlUtil.esc(r.getFacility().getName()) %></td>
                        <td>
                            <div><%= HtmlUtil.esc(r.getUser().getFullName()) %></div>
                            <div class="small text-secondary"><%= HtmlUtil.esc(r.getUser().getStudentId()) %></div>
                        </td>
                        <td><%= stars(r.getRating()) %></td>
                        <td class="text-secondary">
                            <% if (r.getComment() == null || r.getComment().isBlank()) { %>
                                <span class="fst-italic">No comment</span>
                            <% } else { %>
                                <%= HtmlUtil.esc(r.getComment()) %>
                            <% } %>
                        </td>
                        <td>
                            <div class="admin-actions">
                                <form method="post" action="<%= ctx %>/admin/reviews"
                                      data-confirm="Delete this review by <%= HtmlUtil.esc(r.getUser().getFullName()) %>? This cannot be undone.">
                                    <input type="hidden" name="action" value="delete">
                                    <input type="hidden" name="id" value="<%= r.getReviewId() %>">
                                    <input type="hidden" name="back" value="<%= HtmlUtil.esc(back) %>">
                                    <button type="submit" class="btn btn-outline-danger btn-sm">Delete</button>
                                </form>
                            </div>
                        </td>
                    </tr>
                <% } %>
                </tbody>
            </table>
        </div>
        <% } %>
    </div>
    <p class="text-secondary small mt-2">
        Reviews are the users' own words, so they cannot be edited here. Delete only reviews that break the rules
        (offensive, spam or off-topic).
    </p>
    <% } %>
</main>

<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
<script src="<%= ctx %>/js/admin.js"></script>
</body>
</html>
