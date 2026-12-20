<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="java.util.List, java.util.Map, java.time.LocalDate, java.time.LocalTime" %>
<%@ page import="com.sportbooking.entity.Equipment, com.sportbooking.entity.FacilityCategory, com.sportbooking.util.HtmlUtil" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="activePage" value="equipments" scope="request"/>
<%
    String ctx = request.getContextPath();
    String message = (String) request.getAttribute("adminMessage");
    String error = (String) request.getAttribute("adminError");
    @SuppressWarnings("unchecked")
    List<Equipment> equipment = (List<Equipment>) request.getAttribute("equipment");
    @SuppressWarnings("unchecked")
    List<FacilityCategory> categories = (List<FacilityCategory>) request.getAttribute("categories");
    @SuppressWarnings("unchecked")
    Map<Integer, Long> usageCounts = (Map<Integer, Long>) request.getAttribute("usageCounts");
    @SuppressWarnings("unchecked")
    Map<Integer, Long> rented = (Map<Integer, Long>) request.getAttribute("rented");
    LocalDate atDate = (LocalDate) request.getAttribute("atDate");
    @SuppressWarnings("unchecked")
    List<LocalTime[]> slotRanges = (List<LocalTime[]>) request.getAttribute("slotRanges");
    LocalTime slotStart = (LocalTime) request.getAttribute("slotStart");
    LocalTime slotEnd = (LocalTime) request.getAttribute("slotEnd");
    String chosenSlot = slotStart == null ? "" : slotStart + "-" + slotEnd;
    // sent with every form so that after saving we come back to the same time slot
    String keepTime = atDate == null ? "" :
            "<input type=\"hidden\" name=\"atDate\" value=\"" + atDate + "\">"
          + "<input type=\"hidden\" name=\"slot\" value=\"" + chosenSlot + "\">";
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Manage Equipment | Campus Sports Booking</title>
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
            <h1 class="h2 fw-bold mb-0">Manage Equipment</h1>
        </div>
        <button type="button" class="btn btn-brand"
                data-bs-toggle="modal" data-bs-target="#equipmentModal"
                data-modal-title="Add equipment"
                data-field-action="add" data-field-id="" data-field-name="" data-field-category-id=""
                data-field-unit-fee="" data-field-quantity="" data-field-graph="" data-field-description="">
            + Add Equipment
        </button>
    </div>

    <% if (message != null) { %><div class="alert alert-success" role="status"><%= HtmlUtil.esc(message) %></div><% } %>
    <% if (error != null) { %><div class="alert alert-danger" role="alert"><%= HtmlUtil.esc(error) %></div><% } %>

    <!-- which time slot "Rented" and "Loanable" are counted for -->
    <% if (atDate != null) { %>
    <form method="get" action="<%= ctx %>/admin/equipment" class="card mb-3">
        <div class="card-body">
            <div class="row g-2 align-items-end">
                <div class="col-12 col-md-auto">
                    <span class="form-label small fw-semibold d-block">Rented and loanable in time slot</span>
                </div>
                <div class="col-6 col-md-3">
                    <label for="at-date" class="visually-hidden">Date</label>
                    <input type="date" id="at-date" name="atDate" class="form-control" value="<%= atDate %>" required
                           onchange="this.form.submit()">
                </div>
                <div class="col-6 col-md-3">
                    <label for="at-slot" class="visually-hidden">Time slot</label>
                    <select id="at-slot" name="slot" class="form-select" data-autosubmit>
                        <% if (slotRanges == null || slotRanges.isEmpty()) { %>
                            <option value="">No time slots yet</option>
                        <% } else for (LocalTime[] r : slotRanges) {
                               String v = r[0] + "-" + r[1]; %>
                            <option value="<%= v %>" <%= v.equals(chosenSlot) ? "selected" : "" %>><%= r[0] %> &ndash; <%= r[1] %></option>
                        <% } %>
                    </select>
                </div>
                <div class="col-12 col-md-auto d-flex gap-2">
                    <a href="<%= ctx %>/admin/equipment" class="btn btn-outline-secondary">Current slot</a>
                </div>
            </div>
        </div>
    </form>
    <% } %>

    <% if (equipment != null) { %>
    <div class="card">
        <% if (equipment.isEmpty()) { %>
            <div class="card-body text-center text-secondary py-5">No equipment yet.</div>
        <% } else { %>
        <div class="table-responsive">
            <table class="table admin-table">
                <thead>
                    <tr>
                        <th scope="col">Item</th>
                        <th scope="col">For category</th>
                        <th scope="col" class="text-end">Rental fee</th>
                        <th scope="col">Status</th>
                        <th scope="col" class="text-center">Rented</th>
                        <th scope="col" class="text-center">Loanable</th>
                        <th scope="col" class="text-end">Actions</th>
                    </tr>
                </thead>
                <tbody>
                <% for (Equipment e : equipment) {
                       long used = usageCounts.getOrDefault(e.getEquipmentId(), 0L);
                       long rentedNow = rented == null ? 0L : rented.getOrDefault(e.getEquipmentId(), 0L);
                       long loanable = Math.max(0L, e.getQuantity() - rentedNow);
                       boolean available = loanable > 0;
                       FacilityCategory c = e.getCategory(); %>
                    <tr>
                        <td>
                            <div class="fw-semibold"><%= HtmlUtil.esc(e.getName()) %></div>
                            <% if (e.getDescription() != null) { %>
                                <div class="text-secondary small"><%= HtmlUtil.esc(e.getDescription()) %></div>
                            <% } %>
                        </td>
                        <td><%= c == null ? "<span class=\"text-secondary\">-</span>" : HtmlUtil.esc(c.getName()) %></td>
                        <td class="text-end text-nowrap">RM <%= HtmlUtil.money(e.getUnitFee()) %></td>
                        <td><span class="badge <%= available ? "state-available" : "state-unavailable" %>"><%= available ? "Available" : "Unavailable" %></span></td>
                        <td class="text-center"><span class="count-pill"><%= rentedNow %></span></td>
                        <td class="text-center"><span class="count-pill"><%= loanable %></span></td>
                        <td>
                            <div class="admin-actions">
                                <button type="button" class="btn btn-outline-secondary btn-sm"
                                        data-bs-toggle="modal" data-bs-target="#equipmentModal"
                                        data-modal-title="Edit equipment"
                                        data-field-action="edit"
                                        data-field-id="<%= e.getEquipmentId() %>"
                                        data-field-name="<%= HtmlUtil.esc(e.getName()) %>"
                                        data-field-category-id="<%= c == null ? "" : String.valueOf(c.getCategoryId()) %>"
                                        data-field-unit-fee="<%= HtmlUtil.money(e.getUnitFee()) %>"
                                        data-field-quantity="<%= e.getQuantity() %>"
                                        data-field-graph="<%= HtmlUtil.esc(e.getGraph()) %>"
                                        data-field-description="<%= HtmlUtil.esc(e.getDescription()) %>">Edit</button>

                                <form method="post" action="<%= ctx %>/admin/equipment"
                                      data-confirm="Delete &quot;<%= HtmlUtil.esc(e.getName()) %>&quot;?">
                                    <input type="hidden" name="action" value="delete">
                                    <%= keepTime %>
                                    <input type="hidden" name="id" value="<%= e.getEquipmentId() %>">
                                    <button type="submit" class="btn btn-outline-danger btn-sm"
                                            <%= used > 0 ? "disabled title=\"Already rented in a booking - set its total stock to 0 instead\"" : "" %>>Delete</button>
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
        Rented = items lent out in bookings for the time slot above; Loanable = total stock &minus; rented.
        An item is Available while at least one is loanable. Items with a total stock of 0 are hidden on the booking page,
        and items that were ever rented cannot be deleted.
    </p>
    <% } %>
</main>

<!-- Add / Edit pop-up -->
<div class="modal fade" id="equipmentModal" tabindex="-1" aria-labelledby="equipmentModalTitle" aria-hidden="true">
    <div class="modal-dialog">
        <div class="modal-content">
            <form method="post" action="<%= ctx %>/admin/equipment" class="needs-validation" novalidate>
                <input type="hidden" name="action" value="add">
                <input type="hidden" name="id" value="">
                <%= keepTime %>
                <div class="modal-header">
                    <h2 class="modal-title h5" id="equipmentModalTitle">Add equipment</h2>
                    <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
                </div>
                <div class="modal-body">
                    <div class="row g-3">
                        <div class="col-12">
                            <label for="e-name" class="form-label">Name</label>
                            <input type="text" class="form-control" id="e-name" name="name" maxlength="100" required
                                   placeholder="e.g. Badminton Racket">
                            <div class="invalid-feedback">Please enter a name.</div>
                        </div>
                        <div class="col-sm-6">
                            <label for="e-category" class="form-label">For category</label>
                            <select class="form-select" id="e-category" name="categoryId">
                                <option value="">Not linked</option>
                                <% if (categories != null) for (FacilityCategory c : categories) { %>
                                    <option value="<%= c.getCategoryId() %>"><%= HtmlUtil.esc(c.getName()) %></option>
                                <% } %>
                            </select>
                        </div>
                        <div class="col-sm-6">
                            <label for="e-fee" class="form-label">Rental fee (RM)</label>
                            <input type="number" class="form-control" id="e-fee" name="unitFee" min="0" max="999999.99" step="0.01" required>
                            <div class="invalid-feedback">A price of 0 or more, e.g. 5.00.</div>
                        </div>
                        <div class="col-12">
                            <label for="e-qty" class="form-label">Total stock</label>
                            <input type="number" class="form-control" id="e-qty" name="quantity" min="0" max="9999" step="1" required
                                   aria-describedby="e-qty-help">
                            <div id="e-qty-help" class="form-text">How many we own in total (rented + loanable). Raise it when new items arrive.</div>
                            <div class="invalid-feedback">A whole number from 0 to 9999.</div>
                        </div>
                        <div class="col-12">
                            <label for="e-desc" class="form-label">Description <span class="text-secondary">(optional)</span></label>
                            <textarea class="form-control" id="e-desc" name="description" rows="2" maxlength="5000"></textarea>
                        </div>
                        <div class="col-12">
                            <label for="e-graph" class="form-label">Image path <span class="text-secondary">(optional)</span></label>
                            <input type="text" class="form-control" id="e-graph" name="graph" maxlength="255"
                                   placeholder="e.g. images/racket.jpg">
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
