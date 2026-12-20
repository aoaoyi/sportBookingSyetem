<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="java.util.List, java.util.Map" %>
<%@ page import="com.sportbooking.entity.FacilityCategory, com.sportbooking.util.HtmlUtil" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="activePage" value="categories" scope="request"/>
<%
    String ctx = request.getContextPath();
    String message = (String) request.getAttribute("adminMessage");
    String error = (String) request.getAttribute("adminError");
    @SuppressWarnings("unchecked")
    List<FacilityCategory> categories = (List<FacilityCategory>) request.getAttribute("categories");
    @SuppressWarnings("unchecked")
    Map<Integer, Long> facilityCounts = (Map<Integer, Long>) request.getAttribute("facilityCounts");
    @SuppressWarnings("unchecked")
    Map<Integer, Long> equipmentCounts = (Map<Integer, Long>) request.getAttribute("equipmentCounts");
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Manage Categories | Campus Sports Booking</title>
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
            <h1 class="h2 fw-bold mb-0">Manage Categories</h1>
        </div>
        <button type="button" class="btn btn-brand"
                data-bs-toggle="modal" data-bs-target="#categoryModal"
                data-modal-title="Add category"
                data-field-action="add" data-field-id="" data-field-name="" data-field-description="">
            + Add Category
        </button>
    </div>

    <% if (message != null) { %><div class="alert alert-success" role="status"><%= HtmlUtil.esc(message) %></div><% } %>
    <% if (error != null) { %><div class="alert alert-danger" role="alert"><%= HtmlUtil.esc(error) %></div><% } %>

    <% if (categories != null) { %>
    <div class="card">
        <% if (categories.isEmpty()) { %>
            <div class="card-body text-center text-secondary py-5">No categories yet. Add the first one.</div>
        <% } else { %>
        <div class="table-responsive">
            <table class="table admin-table">
                <thead>
                    <tr>
                        <th scope="col">Name</th>
                        <th scope="col">Description</th>
                        <th scope="col" class="text-center">Facilities</th>
                        <th scope="col" class="text-center">Equipment</th>
                        <th scope="col" class="text-end">Actions</th>
                    </tr>
                </thead>
                <tbody>
                <% for (FacilityCategory c : categories) {
                       long facilities = facilityCounts.getOrDefault(c.getCategoryId(), 0L);
                       long equipment = equipmentCounts.getOrDefault(c.getCategoryId(), 0L); %>
                    <tr>
                        <td class="fw-semibold"><%= HtmlUtil.esc(c.getName()) %></td>
                        <td class="text-secondary"><%= HtmlUtil.esc(c.getDescription()) %></td>
                        <td class="text-center"><span class="count-pill"><%= facilities %></span></td>
                        <td class="text-center"><span class="count-pill"><%= equipment %></span></td>
                        <td>
                            <div class="admin-actions">
                                <button type="button" class="btn btn-outline-secondary btn-sm"
                                        data-bs-toggle="modal" data-bs-target="#categoryModal"
                                        data-modal-title="Edit category"
                                        data-field-action="edit"
                                        data-field-id="<%= c.getCategoryId() %>"
                                        data-field-name="<%= HtmlUtil.esc(c.getName()) %>"
                                        data-field-description="<%= HtmlUtil.esc(c.getDescription()) %>">Edit</button>
                                <form method="post" action="<%= ctx %>/admin/categories"
                                      data-confirm="Delete the category &quot;<%= HtmlUtil.esc(c.getName()) %>&quot;?">
                                    <input type="hidden" name="action" value="delete">
                                    <input type="hidden" name="id" value="<%= c.getCategoryId() %>">
                                    <button type="submit" class="btn btn-outline-danger btn-sm"
                                            <%= facilities > 0 ? "disabled title=\"Move or delete its facilities first\"" : "" %>>Delete</button>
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
    <p class="text-secondary small mt-2">A category that still has facilities cannot be deleted.</p>
    <% } %>
</main>

<!-- Add / Edit pop-up (the button that opens it fills in the fields) -->
<div class="modal fade" id="categoryModal" tabindex="-1" aria-labelledby="categoryModalTitle" aria-hidden="true">
    <div class="modal-dialog">
        <div class="modal-content">
            <form method="post" action="<%= ctx %>/admin/categories" class="needs-validation" novalidate>
                <input type="hidden" name="action" value="add">
                <input type="hidden" name="id" value="">
                <div class="modal-header">
                    <h2 class="modal-title h5" id="categoryModalTitle">Add category</h2>
                    <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
                </div>
                <div class="modal-body">
                    <div class="mb-3">
                        <label for="cat-name" class="form-label">Name</label>
                        <input type="text" class="form-control" id="cat-name" name="name" maxlength="50" required
                               placeholder="e.g. Racket Sports">
                        <div class="invalid-feedback">Please enter a name (max 50 characters).</div>
                    </div>
                    <div>
                        <label for="cat-desc" class="form-label">Description <span class="text-secondary">(optional)</span></label>
                        <textarea class="form-control" id="cat-desc" name="description" rows="3" maxlength="255"></textarea>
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
