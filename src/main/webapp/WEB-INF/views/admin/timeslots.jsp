<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="java.util.List, java.util.Map, java.time.Duration, java.time.LocalTime" %>
<%@ page import="com.sportbooking.entity.Facility, com.sportbooking.entity.TimeSlot, com.sportbooking.util.HtmlUtil" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="activePage" value="timeslots" scope="request"/>
<%
    String ctx = request.getContextPath();
    String message = (String) request.getAttribute("adminMessage");
    String error = (String) request.getAttribute("adminError");
    @SuppressWarnings("unchecked")
    List<Facility> facilities = (List<Facility>) request.getAttribute("facilities");
    Facility facility = (Facility) request.getAttribute("facility");
    @SuppressWarnings("unchecked")
    List<TimeSlot> slots = (List<TimeSlot>) request.getAttribute("slots");
    @SuppressWarnings("unchecked")
    Map<Integer, Long> usageCounts = (Map<Integer, Long>) request.getAttribute("usageCounts");
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Manage Time Slots | Campus Sports Booking</title>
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
            <h1 class="h2 fw-bold mb-0">Manage Time Slots</h1>
        </div>
        <% if (facility != null) { %>
        <div class="d-flex flex-wrap gap-2">
            <button type="button" class="btn btn-outline-brand"
                    data-bs-toggle="modal" data-bs-target="#generateModal">Generate Slots</button>
            <button type="button" class="btn btn-brand"
                    data-bs-toggle="modal" data-bs-target="#slotModal"
                    data-modal-title="Add time slot"
                    data-field-action="add" data-field-id="" data-field-start-time="" data-field-end-time=""
                    data-field-status="available">+ Add Slot</button>
        </div>
        <% } %>
    </div>

    <% if (message != null) { %><div class="alert alert-success" role="status"><%= HtmlUtil.esc(message) %></div><% } %>
    <% if (error != null) { %><div class="alert alert-danger" role="alert"><%= HtmlUtil.esc(error) %></div><% } %>

    <% if (facilities != null && facilities.isEmpty()) { %>
        <div class="alert alert-warning">There are no facilities yet. Add one under Manage Facilities first.</div>
    <% } %>

    <% if (facility != null) { %>
    <!-- choose facility + opening hours -->
    <div class="card mb-3">
        <div class="card-body">
            <div class="row g-3 align-items-end">
                <div class="col-lg-5">
                    <form method="get" action="<%= ctx %>/admin/timeslots" class="m-0">
                        <label for="ts-facility" class="form-label fw-semibold">Facility</label>
                        <select class="form-select" id="ts-facility" name="facilityId" data-autosubmit>
                            <% for (Facility f : facilities) { %>
                                <option value="<%= f.getFacilityId() %>" <%= f.getFacilityId().equals(facility.getFacilityId()) ? "selected" : "" %>>
                                    <%= HtmlUtil.esc(f.getName()) %><%= f.isAvailable() ? "" : " (unavailable)" %>
                                </option>
                            <% } %>
                        </select>
                    </form>
                </div>
                <div class="col-lg-7">
                    <form method="post" action="<%= ctx %>/admin/timeslots" class="hours-form needs-validation" novalidate>
                        <input type="hidden" name="action" value="hours">
                        <input type="hidden" name="facilityId" value="<%= facility.getFacilityId() %>">
                        <div>
                            <label for="ts-open" class="form-label fw-semibold">Opens</label>
                            <input type="time" class="form-control" id="ts-open" name="openTime"
                                   value="<%= facility.getOpenTime() %>" required>
                        </div>
                        <div>
                            <label for="ts-close" class="form-label fw-semibold">Closes</label>
                            <input type="time" class="form-control" id="ts-close" name="closeTime"
                                   value="<%= facility.getCloseTime() %>" data-after="openTime" required>
                            <div class="invalid-feedback">Must be after opening time.</div>
                        </div>
                        <button type="submit" class="btn btn-outline-brand">Save opening hours</button>
                    </form>
                </div>
            </div>
        </div>
    </div>

    <!-- slots of the chosen facility -->
    <div class="card">
        <% if (slots.isEmpty()) { %>
            <div class="card-body text-center text-secondary py-5">
                <%= HtmlUtil.esc(facility.getName()) %> has no time slots yet.
                Use <strong>Generate Slots</strong> to fill the opening hours.
            </div>
        <% } else { %>
        <div class="table-responsive">
            <table class="table admin-table">
                <thead>
                    <tr>
                        <th scope="col">Time</th>
                        <th scope="col">Length</th>
                        <th scope="col">Status</th>
                        <th scope="col" class="text-center">Bookings</th>
                        <th scope="col" class="text-end">Actions</th>
                    </tr>
                </thead>
                <tbody>
                <% // "covered" = up to when the opening hours are already covered by slots;
                   // a slot that starts later leaves a gap, shown as a grey row
                   LocalTime covered = facility.getOpenTime();
                   LocalTime close = facility.getCloseTime();
                   for (TimeSlot t : slots) {
                       if (t.getStartTime().isAfter(covered) && covered.isBefore(close)) {
                           LocalTime gapEnd = t.getStartTime().isBefore(close) ? t.getStartTime() : close; %>
                    <tr class="slot-gap">
                        <td class="text-nowrap"><%= covered %> - <%= gapEnd %></td>
                        <td colspan="4">No slot - users cannot book this time. Add a slot or use Generate Slots to fill it.</td>
                    </tr>
                <%     }
                       if (t.getEndTime().isAfter(covered)) { covered = t.getEndTime(); }
                       long used = usageCounts.getOrDefault(t.getSlotId(), 0L);
                       boolean open = "available".equals(t.getStatus());
                       long minutes = Duration.between(t.getStartTime(), t.getEndTime()).toMinutes(); %>
                    <tr>
                        <td class="fw-semibold text-nowrap"><%= t.getStartTime() %> - <%= t.getEndTime() %></td>
                        <td class="text-secondary"><%= minutes %> min</td>
                        <td><span class="badge state-<%= HtmlUtil.esc(t.getStatus()) %>"><%= open ? "Open" : "Closed" %></span></td>
                        <td class="text-center"><span class="count-pill"><%= used %></span></td>
                        <td>
                            <div class="admin-actions">
                                <button type="button" class="btn btn-outline-secondary btn-sm"
                                        data-bs-toggle="modal" data-bs-target="#slotModal"
                                        data-modal-title="Edit time slot"
                                        data-field-action="edit"
                                        data-field-id="<%= t.getSlotId() %>"
                                        data-field-start-time="<%= t.getStartTime() %>"
                                        data-field-end-time="<%= t.getEndTime() %>"
                                        data-field-status="<%= HtmlUtil.esc(t.getStatus()) %>">Edit</button>

                                <!-- open / close this slot -->
                                <form method="post" action="<%= ctx %>/admin/timeslots">
                                    <input type="hidden" name="action" value="edit">
                                    <input type="hidden" name="facilityId" value="<%= facility.getFacilityId() %>">
                                    <input type="hidden" name="id" value="<%= t.getSlotId() %>">
                                    <input type="hidden" name="startTime" value="<%= t.getStartTime() %>">
                                    <input type="hidden" name="endTime" value="<%= t.getEndTime() %>">
                                    <input type="hidden" name="status" value="<%= open ? "unavailable" : "available" %>">
                                    <button type="submit" class="btn btn-outline-secondary btn-sm"><%= open ? "Close" : "Open" %></button>
                                </form>

                                <form method="post" action="<%= ctx %>/admin/timeslots"
                                      data-confirm="Delete the slot <%= t.getStartTime() %> - <%= t.getEndTime() %>?">
                                    <input type="hidden" name="action" value="delete">
                                    <input type="hidden" name="facilityId" value="<%= facility.getFacilityId() %>">
                                    <input type="hidden" name="id" value="<%= t.getSlotId() %>">
                                    <button type="submit" class="btn btn-outline-danger btn-sm"
                                            <%= used > 0 ? "disabled title=\"Used in bookings - close it instead\"" : "" %>>Delete</button>
                                </form>
                            </div>
                        </td>
                    </tr>
                <% }
                   if (covered.isBefore(close)) { %>
                    <tr class="slot-gap">
                        <td class="text-nowrap"><%= covered %> - <%= close %></td>
                        <td colspan="4">No slot - users cannot book this time. Add a slot or use Generate Slots to fill it.</td>
                    </tr>
                <% } %>
                </tbody>
            </table>
        </div>
        <% } %>
    </div>
    <p class="text-secondary small mt-2">
        Closed slots cannot be booked. Slots that are already in bookings can be closed but not moved or deleted.
    </p>
    <% } %>
</main>

<% if (facility != null) { %>
<!-- Add / Edit slot pop-up -->
<div class="modal fade" id="slotModal" tabindex="-1" aria-labelledby="slotModalTitle" aria-hidden="true">
    <div class="modal-dialog">
        <div class="modal-content">
            <form method="post" action="<%= ctx %>/admin/timeslots" class="needs-validation" novalidate>
                <input type="hidden" name="action" value="add">
                <input type="hidden" name="id" value="">
                <input type="hidden" name="facilityId" value="<%= facility.getFacilityId() %>">
                <div class="modal-header">
                    <h2 class="modal-title h5" id="slotModalTitle">Add time slot</h2>
                    <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
                </div>
                <div class="modal-body">
                    <p class="text-secondary small">
                        <%= HtmlUtil.esc(facility.getName()) %> is open
                        <%= facility.getOpenTime() %> - <%= facility.getCloseTime() %>.
                    </p>
                    <div class="row g-3">
                        <div class="col-6">
                            <label for="s-start" class="form-label">Start</label>
                            <input type="time" class="form-control" id="s-start" name="startTime"
                                   min="<%= facility.getOpenTime() %>" max="<%= facility.getCloseTime() %>" required>
                            <div class="invalid-feedback">Within the opening hours.</div>
                        </div>
                        <div class="col-6">
                            <label for="s-end" class="form-label">End</label>
                            <input type="time" class="form-control" id="s-end" name="endTime" data-after="startTime"
                                   min="<%= facility.getOpenTime() %>" max="<%= facility.getCloseTime() %>" required>
                            <div class="invalid-feedback">After the start, within the opening hours.</div>
                        </div>
                        <div class="col-12">
                            <label for="s-status" class="form-label">Status</label>
                            <select class="form-select" id="s-status" name="status">
                                <option value="available">Open (can be booked)</option>
                                <option value="unavailable">Closed</option>
                            </select>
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

<!-- Generate slots pop-up -->
<div class="modal fade" id="generateModal" tabindex="-1" aria-labelledby="generateModalTitle" aria-hidden="true">
    <div class="modal-dialog">
        <div class="modal-content">
            <form method="post" action="<%= ctx %>/admin/timeslots">
                <input type="hidden" name="action" value="generate">
                <input type="hidden" name="facilityId" value="<%= facility.getFacilityId() %>">
                <div class="modal-header">
                    <h2 class="modal-title h5" id="generateModalTitle">Generate slots</h2>
                    <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
                </div>
                <div class="modal-body">
                    <p>
                        Fill the opening hours of <strong><%= HtmlUtil.esc(facility.getName()) %></strong>
                        (<%= facility.getOpenTime() %> - <%= facility.getCloseTime() %>) with slots.
                        Existing slots are kept; only the gaps are filled.
                    </p>
                    <label for="g-minutes" class="form-label">Length of each slot</label>
                    <select class="form-select" id="g-minutes" name="minutes">
                        <option value="30">30 minutes</option>
                        <option value="60" selected>1 hour</option>
                        <option value="90">1.5 hours</option>
                        <option value="120">2 hours</option>
                    </select>
                </div>
                <div class="modal-footer">
                    <button type="button" class="btn btn-outline-secondary" data-bs-dismiss="modal">Cancel</button>
                    <button type="submit" class="btn btn-brand">Generate</button>
                </div>
            </form>
        </div>
    </div>
</div>
<% } %>

<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
<script src="<%= ctx %>/js/admin.js"></script>
</body>
</html>
