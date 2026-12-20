<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="java.util.List, java.util.Map" %>
<%@ page import="com.sportbooking.entity.Facility, com.sportbooking.entity.FacilityCategory, com.sportbooking.util.HtmlUtil" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="activePage" value="facilities" scope="request"/>
<%
    String ctx = request.getContextPath();
    String message = (String) request.getAttribute("adminMessage");
    String error = (String) request.getAttribute("adminError");
    @SuppressWarnings("unchecked")
    List<Facility> facilities = (List<Facility>) request.getAttribute("facilities");
    @SuppressWarnings("unchecked")
    List<FacilityCategory> categories = (List<FacilityCategory>) request.getAttribute("categories");
    @SuppressWarnings("unchecked")
    Map<Integer, Long> bookingCounts = (Map<Integer, Long>) request.getAttribute("bookingCounts");
    boolean noCategories = categories == null || categories.isEmpty();
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Manage Facilities | Campus Sports Booking</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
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
            <h1 class="h2 fw-bold mb-0">Manage Facilities</h1>
        </div>
        <button type="button" class="btn btn-brand" <%= noCategories ? "disabled" : "" %>
                data-bs-toggle="modal" data-bs-target="#facilityModal"
                data-modal-title="Add facility"
                data-field-action="add" data-field-id="" data-field-name="" data-field-category-id=""
                data-field-location="" data-field-capacity="" data-field-rate-per-hour=""
                data-field-status="available" data-field-open-time="08:00" data-field-close-time="22:00"
                data-field-facility-rules="" data-field-graph="" data-field-description="">
            + Add Facility
        </button>
    </div>

    <% if (noCategories) { %>
        <div class="alert alert-warning">Add a category first (Manage Categories) - every facility needs one.</div>
    <% } %>
    <% if (message != null) { %><div class="alert alert-success" role="status"><%= HtmlUtil.esc(message) %></div><% } %>
    <% if (error != null) { %><div class="alert alert-danger" role="alert"><%= HtmlUtil.esc(error) %></div><% } %>

    <% if (facilities != null) { %>
    <div class="card">
        <% if (facilities.isEmpty()) { %>
            <div class="card-body text-center text-secondary py-5">No facilities yet.</div>
        <% } else { %>
        <div class="table-responsive">
            <table class="table admin-table">
                <thead>
                    <tr>
                        <th scope="col">Facility</th>
                        <th scope="col">Category</th>
                        <th scope="col" class="text-end">Capacity</th>
                        <th scope="col" class="text-end">Rate / hour</th>
                        <th scope="col">Hours</th>
                        <th scope="col">Status</th>
                        <th scope="col" class="text-center">Bookings</th>
                        <th scope="col" class="text-end">Actions</th>
                    </tr>
                </thead>
                <tbody>
                <% for (Facility f : facilities) {
                       long bookings = bookingCounts.getOrDefault(f.getFacilityId(), 0L);
                       boolean available = f.isAvailable(); %>
                    <tr>
                        <td>
                            <div class="fw-semibold"><%= HtmlUtil.esc(f.getName()) %></div>
                            <div class="text-secondary small"><%= HtmlUtil.esc(f.getLocation()) %></div>
                        </td>
                        <td><%= HtmlUtil.esc(f.getCategory().getName()) %></td>
                        <td class="text-end"><%= f.getCapacity() %></td>
                        <td class="text-end text-nowrap">RM <%= HtmlUtil.money(f.getRatePerHour()) %></td>
                        <td class="text-nowrap"><%= f.getOpenTime() %> - <%= f.getCloseTime() %></td>
                        <td>
                            <span class="badge state-<%= HtmlUtil.esc(f.getStatus()) %>">
                                <%= available ? "Available" : "Unavailable" %>
                            </span>
                        </td>
                        <td class="text-center"><span class="count-pill"><%= bookings %></span></td>
                        <td>
                            <div class="admin-actions">
                                <button type="button" class="btn btn-outline-secondary btn-sm"
                                        data-bs-toggle="modal" data-bs-target="#facilityModal"
                                        data-modal-title="Edit facility"
                                        data-field-action="edit"
                                        data-field-id="<%= f.getFacilityId() %>"
                                        data-field-name="<%= HtmlUtil.esc(f.getName()) %>"
                                        data-field-category-id="<%= f.getCategory().getCategoryId() %>"
                                        data-field-location="<%= HtmlUtil.esc(f.getLocation()) %>"
                                        data-field-capacity="<%= f.getCapacity() %>"
                                        data-field-rate-per-hour="<%= HtmlUtil.money(f.getRatePerHour()) %>"
                                        data-field-status="<%= HtmlUtil.esc(f.getStatus()) %>"
                                        data-field-open-time="<%= f.getOpenTime() %>"
                                        data-field-close-time="<%= f.getCloseTime() %>"
                                        data-field-facility-rules="<%= HtmlUtil.esc(f.getFacilityRules()) %>"
                                        data-field-graph="<%= HtmlUtil.esc(f.getGraph()) %>"
                                        data-field-description="<%= HtmlUtil.esc(f.getDescription()) %>">Edit</button>

                                <!-- quick maintenance switch -->
                                <form method="post" action="<%= ctx %>/admin/facilities">
                                    <input type="hidden" name="action" value="status">
                                    <input type="hidden" name="id" value="<%= f.getFacilityId() %>">
                                    <input type="hidden" name="status" value="<%= available ? "unavailable" : "available" %>">
                                    <button type="submit" class="btn btn-outline-secondary btn-sm">
                                        <%= available ? "Mark unavailable" : "Mark available" %>
                                    </button>
                                </form>

                                <form method="post" action="<%= ctx %>/admin/facilities"
                                      data-confirm="Delete &quot;<%= HtmlUtil.esc(f.getName()) %>&quot;? Its time slots and reviews are deleted too.">
                                    <input type="hidden" name="action" value="delete">
                                    <input type="hidden" name="id" value="<%= f.getFacilityId() %>">
                                    <button type="submit" class="btn btn-outline-danger btn-sm"
                                            <%= bookings > 0 ? "disabled title=\"Has bookings - mark it unavailable instead\"" : "" %>>Delete</button>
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
        Unavailable facilities (e.g. under maintenance) cannot be booked. Facilities with bookings cannot be deleted.
    </p>
    <% } %>
</main>

<!-- Add / Edit pop-up -->
<div class="modal fade" id="facilityModal" tabindex="-1" aria-labelledby="facilityModalTitle" aria-hidden="true">
    <div class="modal-dialog modal-lg modal-dialog-scrollable">
        <div class="modal-content">
            <form method="post" action="<%= ctx %>/admin/facilities" class="needs-validation" novalidate>
                <input type="hidden" name="action" value="add">
                <input type="hidden" name="id" value="">
                <div class="modal-header">
                    <h2 class="modal-title h5" id="facilityModalTitle">Add facility</h2>
                    <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
                </div>
                <div class="modal-body">
                    <div class="row g-3">
                        <div class="col-md-6">
                            <label for="f-name" class="form-label">Name</label>
                            <input type="text" class="form-control" id="f-name" name="name" maxlength="100" required
                                   placeholder="e.g. Badminton Court 3">
                            <div class="invalid-feedback">Please enter a name.</div>
                        </div>
                        <div class="col-md-6">
                            <label for="f-category" class="form-label">Category</label>
                            <select class="form-select" id="f-category" name="categoryId" required>
                                <option value="">Choose...</option>
                                <% if (categories != null) for (FacilityCategory c : categories) { %>
                                    <option value="<%= c.getCategoryId() %>"><%= HtmlUtil.esc(c.getName()) %></option>
                                <% } %>
                            </select>
                            <div class="invalid-feedback">Please choose a category.</div>
                        </div>
                        <div class="col-12">
                            <label for="f-location" class="form-label">Location</label>
                            <input type="text" class="form-control" id="f-location" name="location" maxlength="150" required
                                   placeholder="e.g. Sports Complex, Level 1">
                            <div class="invalid-feedback">Please enter the location.</div>
                        </div>
                        <div class="col-sm-4">
                            <label for="f-capacity" class="form-label">Capacity (people)</label>
                            <input type="number" class="form-control" id="f-capacity" name="capacity" min="1" max="1000" step="1" required>
                            <div class="invalid-feedback">1 to 1000.</div>
                        </div>
                        <div class="col-sm-4">
                            <label for="f-rate" class="form-label">Rate per hour (RM)</label>
                            <input type="number" class="form-control" id="f-rate" name="ratePerHour" min="0" max="999999.99" step="0.01" required>
                            <div class="invalid-feedback">A price of 0 or more, e.g. 10.00.</div>
                        </div>
                        <div class="col-sm-4">
                            <label for="f-status" class="form-label">Status</label>
                            <select class="form-select" id="f-status" name="status" required>
                                <option value="available">Available</option>
                                <option value="unavailable">Unavailable (maintenance)</option>
                            </select>
                        </div>
                        <div class="col-sm-6">
                            <label for="f-open" class="form-label">Opening time</label>
                            <input type="time" class="form-control" id="f-open" name="openTime" required>
                            <div class="invalid-feedback">Please enter the opening time.</div>
                        </div>
                        <div class="col-sm-6">
                            <label for="f-close" class="form-label">Closing time</label>
                            <input type="time" class="form-control" id="f-close" name="closeTime" data-after="openTime" required>
                            <div class="invalid-feedback">Must be after the opening time.</div>
                        </div>
                        <div class="col-12">
                            <label for="f-rules" class="form-label">Rules <span class="text-secondary">(optional)</span></label>
                            <textarea class="form-control" id="f-rules" name="facilityRules" rows="2" maxlength="5000"></textarea>
                        </div>
                        <div class="col-12">
                            <label for="f-desc" class="form-label">Description <span class="text-secondary">(optional)</span></label>
                            <textarea class="form-control" id="f-desc" name="description" rows="2" maxlength="5000"></textarea>
                        </div>
                        <div class="col-12">
                            <label for="f-graph" class="form-label">Image path <span class="text-secondary">(optional)</span></label>
                            <input type="text" class="form-control" id="f-graph" name="graph" maxlength="255"
                                   placeholder="e.g. images/badminton3.jpg">
                        </div>
                    </div>
                </div>
                <div class="modal-footer">
                    <button type="button" class="btn btn-outline-secondary" data-bs-dismiss="modal">Cancel</button>
                    <button type="submit" class="btn btn-brand">Save</button>
                </div>
            </form>
        </div>
    </div>
</div>

<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
<script src="<%= ctx %>/js/admin.js"></script>
</body>
</html>
