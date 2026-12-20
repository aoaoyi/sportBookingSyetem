<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="java.util.List, java.util.Locale, java.time.LocalDate, java.time.format.DateTimeFormatter" %>
<%@ page import="com.sportbooking.entity.Announcement, com.sportbooking.entity.Facility, com.sportbooking.util.HtmlUtil" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="activePage" value="announcements" scope="request"/>
<%
    String ctx = request.getContextPath();
    String message = (String) request.getAttribute("adminMessage");
    String error = (String) request.getAttribute("adminError");
    @SuppressWarnings("unchecked")
    List<Announcement> announcements = (List<Announcement>) request.getAttribute("announcements");
    @SuppressWarnings("unchecked")
    List<Facility> facilities = (List<Facility>) request.getAttribute("facilities");

    LocalDate today = LocalDate.now();
    DateTimeFormatter shown = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Manage Announcements | Campus Sports Booking</title>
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
            <h1 class="h2 fw-bold mb-0">Manage Announcements</h1>
        </div>
        <button type="button" class="btn btn-brand"
                data-bs-toggle="modal" data-bs-target="#announcementModal"
                data-modal-title="New announcement"
                data-field-action="add" data-field-id="" data-field-title="" data-field-content=""
                data-field-facility-id="" data-field-start-date="<%= today %>" data-field-end-date="<%= today.plusDays(7) %>">
            + New Announcement
        </button>
    </div>

    <% if (message != null) { %><div class="alert alert-success" role="status"><%= HtmlUtil.esc(message) %></div><% } %>
    <% if (error != null) { %><div class="alert alert-danger" role="alert"><%= HtmlUtil.esc(error) %></div><% } %>

    <% if (announcements != null) { %>
    <div class="card">
        <% if (announcements.isEmpty()) { %>
            <div class="card-body text-center text-secondary py-5">No announcements yet. Post the first one.</div>
        <% } else { %>
        <div class="table-responsive">
            <table class="table admin-table">
                <thead>
                    <tr>
                        <th scope="col">Title</th>
                        <th scope="col">Facility</th>
                        <th scope="col">Shown</th>
                        <th scope="col">Status</th>
                        <th scope="col">Posted by</th>
                        <th scope="col" class="text-end">Actions</th>
                    </tr>
                </thead>
                <tbody>
                <% for (Announcement a : announcements) {
                       String state, stateClass;
                       if (today.isBefore(a.getStartDate()))     { state = "Scheduled"; stateClass = "state-scheduled"; }
                       else if (today.isAfter(a.getEndDate()))   { state = "Expired";   stateClass = "state-expired"; }
                       else                                      { state = "Active";    stateClass = "state-active"; }
                       Facility f = a.getFacility(); %>
                    <tr>
                        <td>
                            <div class="fw-semibold"><%= HtmlUtil.esc(a.getTitle()) %></div>
                            <div class="text-secondary small text-clamp"><%= HtmlUtil.esc(a.getContent()) %></div>
                        </td>
                        <td><%= f == null ? "<span class=\"text-secondary\">General</span>" : HtmlUtil.esc(f.getName()) %></td>
                        <td class="text-nowrap small"><%= a.getStartDate().format(shown) %><br>to <%= a.getEndDate().format(shown) %></td>
                        <td><span class="badge <%= stateClass %>"><%= state %></span></td>
                        <td class="small"><%= HtmlUtil.esc(a.getAdmin().getFullName()) %></td>
                        <td>
                            <div class="admin-actions">
                                <button type="button" class="btn btn-outline-secondary btn-sm"
                                        data-bs-toggle="modal" data-bs-target="#announcementModal"
                                        data-modal-title="Edit announcement"
                                        data-field-action="edit"
                                        data-field-id="<%= a.getAnnouncementId() %>"
                                        data-field-title="<%= HtmlUtil.esc(a.getTitle()) %>"
                                        data-field-content="<%= HtmlUtil.esc(a.getContent()) %>"
                                        data-field-facility-id="<%= f == null ? "" : f.getFacilityId() %>"
                                        data-field-start-date="<%= a.getStartDate() %>"
                                        data-field-end-date="<%= a.getEndDate() %>">Edit</button>
                                <form method="post" action="<%= ctx %>/admin/announcements"
                                      data-confirm="Delete the announcement &quot;<%= HtmlUtil.esc(a.getTitle()) %>&quot;?">
                                    <input type="hidden" name="action" value="delete">
                                    <input type="hidden" name="id" value="<%= a.getAnnouncementId() %>">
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
        Users see an announcement only between its two dates. Leave the facility empty for a general announcement.
    </p>
    <% } %>
</main>

<!-- Add / Edit pop-up -->
<div class="modal fade" id="announcementModal" tabindex="-1" aria-labelledby="announcementModalTitle" aria-hidden="true">
    <div class="modal-dialog modal-lg">
        <div class="modal-content">
            <form method="post" action="<%= ctx %>/admin/announcements" class="needs-validation" novalidate>
                <input type="hidden" name="action" value="add">
                <input type="hidden" name="id" value="">
                <div class="modal-header">
                    <h2 class="modal-title h5" id="announcementModalTitle">New announcement</h2>
                    <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
                </div>
                <div class="modal-body">
                    <div class="mb-3">
                        <label for="an-title" class="form-label">Title</label>
                        <input type="text" class="form-control" id="an-title" name="title" maxlength="150" required
                               placeholder="e.g. Swimming pool closed for cleaning">
                        <div class="invalid-feedback">Please enter a title (max 150 characters).</div>
                    </div>
                    <div class="mb-3">
                        <label for="an-content" class="form-label">Content</label>
                        <textarea class="form-control" id="an-content" name="content" rows="5" maxlength="5000" required></textarea>
                        <div class="invalid-feedback">Please write the announcement.</div>
                    </div>
                    <div class="row g-3">
                        <div class="col-md-6">
                            <label for="an-facility" class="form-label">Facility <span class="text-secondary">(optional)</span></label>
                            <select class="form-select" id="an-facility" name="facilityId">
                                <option value="">General (all facilities)</option>
                                <% if (facilities != null) for (Facility f : facilities) { %>
                                    <option value="<%= f.getFacilityId() %>"><%= HtmlUtil.esc(f.getName()) %></option>
                                <% } %>
                            </select>
                        </div>
                        <div class="col-6 col-md-3">
                            <label for="an-start" class="form-label">Show from</label>
                            <input type="date" class="form-control" id="an-start" name="startDate" required>
                            <div class="invalid-feedback">Please pick a date.</div>
                        </div>
                        <div class="col-6 col-md-3">
                            <label for="an-end" class="form-label">Show until</label>
                            <input type="date" class="form-control" id="an-end" name="endDate" data-not-before="startDate" required>
                            <div class="invalid-feedback">Cannot be before "Show from".</div>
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
