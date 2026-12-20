<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="java.util.List, java.util.LinkedHashSet, java.util.Set" %>
<%@ page import="com.sportbooking.entity.Faq, com.sportbooking.util.HtmlUtil" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="activePage" value="faqs" scope="request"/>
<%
    String ctx = request.getContextPath();
    String message = (String) request.getAttribute("adminMessage");
    String error = (String) request.getAttribute("adminError");
    @SuppressWarnings("unchecked")
    List<Faq> faqs = (List<Faq>) request.getAttribute("faqs");
    @SuppressWarnings("unchecked")
    List<String> used = (List<String>) request.getAttribute("faqCategories");

    // suggestions for the category box: the usual ones + any already used
    Set<String> suggestions = new LinkedHashSet<>(List.of("Booking", "Payment", "Facilities", "Account"));
    if (used != null) suggestions.addAll(used);
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Manage FAQ | Campus Sports Booking</title>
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
            <h1 class="h2 fw-bold mb-0">Manage FAQ</h1>
        </div>
        <button type="button" class="btn btn-brand"
                data-bs-toggle="modal" data-bs-target="#faqModal"
                data-modal-title="Add question"
                data-field-action="add" data-field-id="" data-field-question="" data-field-answer="" data-field-category="">
            + Add Question
        </button>
    </div>

    <% if (message != null) { %><div class="alert alert-success" role="status"><%= HtmlUtil.esc(message) %></div><% } %>
    <% if (error != null) { %><div class="alert alert-danger" role="alert"><%= HtmlUtil.esc(error) %></div><% } %>

    <% if (faqs != null) { %>
    <div class="card">
        <% if (faqs.isEmpty()) { %>
            <div class="card-body text-center text-secondary py-5">The FAQ is empty. Add the first question.</div>
        <% } else { %>
        <div class="table-responsive">
            <table class="table admin-table">
                <thead>
                    <tr>
                        <th scope="col">Question</th>
                        <th scope="col">Answer</th>
                        <th scope="col" class="text-end">Actions</th>
                    </tr>
                </thead>
                <tbody>
                <% String lastCategory = null;
                   for (Faq f : faqs) {
                       if (!f.getCategory().equals(lastCategory)) {
                           lastCategory = f.getCategory(); %>
                    <tr class="faq-group-row"><td colspan="3"><%= HtmlUtil.esc(lastCategory) %></td></tr>
                <%     } %>
                    <tr>
                        <td class="fw-semibold"><%= HtmlUtil.esc(f.getQuestion()) %></td>
                        <td class="text-secondary"><div class="text-clamp"><%= HtmlUtil.esc(f.getAnswer()) %></div></td>
                        <td>
                            <div class="admin-actions">
                                <button type="button" class="btn btn-outline-secondary btn-sm"
                                        data-bs-toggle="modal" data-bs-target="#faqModal"
                                        data-modal-title="Edit question"
                                        data-field-action="edit"
                                        data-field-id="<%= f.getFaqId() %>"
                                        data-field-question="<%= HtmlUtil.esc(f.getQuestion()) %>"
                                        data-field-answer="<%= HtmlUtil.esc(f.getAnswer()) %>"
                                        data-field-category="<%= HtmlUtil.esc(f.getCategory()) %>">Edit</button>
                                <form method="post" action="<%= ctx %>/admin/faqs"
                                      data-confirm="Delete this question from the FAQ?">
                                    <input type="hidden" name="action" value="delete">
                                    <input type="hidden" name="id" value="<%= f.getFaqId() %>">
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
    <p class="text-secondary small mt-2">Questions are grouped by category on the FAQ page, in the order they were added.</p>
    <% } %>
</main>

<!-- Add / Edit pop-up -->
<div class="modal fade" id="faqModal" tabindex="-1" aria-labelledby="faqModalTitle" aria-hidden="true">
    <div class="modal-dialog modal-lg">
        <div class="modal-content">
            <form method="post" action="<%= ctx %>/admin/faqs" class="needs-validation" novalidate>
                <input type="hidden" name="action" value="add">
                <input type="hidden" name="id" value="">
                <div class="modal-header">
                    <h2 class="modal-title h5" id="faqModalTitle">Add question</h2>
                    <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
                </div>
                <div class="modal-body">
                    <div class="mb-3">
                        <label for="faq-category" class="form-label">Category</label>
                        <input type="text" class="form-control" id="faq-category" name="category" maxlength="50" required
                               list="faq-category-list" placeholder="Pick one or type a new category">
                        <datalist id="faq-category-list">
                            <% for (String c : suggestions) { %><option value="<%= HtmlUtil.esc(c) %>"><% } %>
                        </datalist>
                        <div class="invalid-feedback">Please enter a category (max 50 characters).</div>
                    </div>
                    <div class="mb-3">
                        <label for="faq-question" class="form-label">Question</label>
                        <input type="text" class="form-control" id="faq-question" name="question" maxlength="255" required
                               placeholder="e.g. How long do I have to pay for a booking?">
                        <div class="invalid-feedback">Please enter the question (max 255 characters).</div>
                    </div>
                    <div>
                        <label for="faq-answer" class="form-label">Answer</label>
                        <textarea class="form-control" id="faq-answer" name="answer" rows="5" maxlength="5000" required></textarea>
                        <div class="invalid-feedback">Please write the answer.</div>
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
