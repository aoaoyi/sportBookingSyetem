<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<% String ctx = request.getContextPath(); %>

<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>Contact</title>
<link
	href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0-alpha3/dist/css/bootstrap.min.css"
	rel="stylesheet">
<link rel="stylesheet" href="<%= ctx %>/css/header.css">
<link rel="stylesheet" href="<%= ctx %>/css/footer.css">
<link rel="stylesheet" href="<%= ctx %>/css/content.css">
</head>
<body class="d-flex flex-column min-vh-100">

<jsp:include page="/WEB-INF/views/fragments/header.jsp"/> <!--header-->

<main class="flex-grow-1 d-flex justify-content-center align-items-start px-3 py-5">
    <div class="content-card">
        <h1>Contact Us</h1>
        <p>Have a question about a booking or a facility? Reach us using the details below.</p>

        <h2>Sport @ Campus</h2>
        <ul>
            <li>Email: <a href="mailto:sport_campus@gmail.com">sport_campus@gmail.com</a></li>
            <li>Phone: <a href="tel:+60123456789">+60 123456789</a></li>
        </ul>

        <p>For booking rules and cancellations, see the
           <a href="${pageContext.request.contextPath}/policy">Booking Policy</a>.</p>
    </div>
</main>

<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>	
<jsp:include page="/WEB-INF/views/fragments/footer.jsp"/> <!--footer-->

</body>
</html>
