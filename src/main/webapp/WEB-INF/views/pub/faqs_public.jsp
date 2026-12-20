<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<% String ctx = request.getContextPath(); %>

<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>FAQ</title>
<link
	href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0-alpha3/dist/css/bootstrap.min.css"
	rel="stylesheet">
<link rel="stylesheet" href="<%= ctx %>/css/header.css">
<link rel="stylesheet" href="<%= ctx %>/css/footer.css">
<link rel="stylesheet" href="<%= ctx %>/css/publicFaqs.css">
</head>
<body class="faq-page d-flex flex-column min-vh-100">

<jsp:include page="/WEB-INF/views/fragments/header.jsp"/> <!--header-->

<main class="flex-grow-1 d-flex justify-content-center px-3 py-5">
    <div class="faq-wrap">
        <h1 class="faq-title">Frequently Asked Questions</h1>
        <p class="text-muted mb-0">Filter by category or change the sort order.</p>

        <form method="get" action="${pageContext.request.contextPath}/faqs_public" class="faq-toolbar row g-2 align-items-end">
            <div class="col-12 col-md-5">
                <label for="category" class="form-label fw-semibold mb-1">Category</label>
                <select id="category" name="category" class="form-select">
                    <option value="">All categories</option>
                    <c:forEach var="cat" items="${categories}">
                        <option value="<c:out value='${cat}'/>"
                                ${cat == selectedCategory ? 'selected' : ''}>
                            <c:out value="${cat}"/>
                        </option>
                    </c:forEach>
                </select>
            </div>

            <div class="col-12 col-md-5">
                <label for="sort" class="form-label fw-semibold mb-1">Sort by</label>
                <select id="sort" name="sort" class="form-select">
                    <option value="category_asc"  ${selectedSort == 'category_asc'  ? 'selected' : ''}>Category (A to Z)</option>
                    <option value="category_desc" ${selectedSort == 'category_desc' ? 'selected' : ''}>Category (Z to A)</option>
                    <option value="question"      ${selectedSort == 'question'      ? 'selected' : ''}>Question (A to Z)</option>
                </select>
            </div>

            <div class="col-12 col-md-2 d-grid">
                <button type="submit" class="btn btn-faq">Apply</button>
            </div>
        </form>

        <c:choose>
            <c:when test="${empty faqs}">
                <div class="alert alert-info">No questions found for this category.</div>
            </c:when>
            <c:otherwise>
                <c:forEach var="faq" items="${faqs}">
                    <div class="card faq-card">
                        <div class="card-body">
                            <span class="faq-category"><c:out value="${faq.category}"/></span>
                            <h2 class="faq-question"><c:out value="${faq.question}"/></h2>
                            <p class="faq-answer"><c:out value="${faq.answer}"/></p>
                        </div>
                    </div>
                </c:forEach>
            </c:otherwise>
        </c:choose>
    </div>
</main>

<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>	
<jsp:include page="/WEB-INF/views/fragments/footer.jsp"/> <!--footer-->

</body>
</html>