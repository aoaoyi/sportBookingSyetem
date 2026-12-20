<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="activePage" value="about" scope="request"/>
<% String ctx = request.getContextPath(); %>

<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>About</title>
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
        <h1>About Campus Sport Booking</h1>
        <p>Campus Sport Booking lets students and staff check availability and reserve
           sport facilities on campus, without queues or double bookings.</p>

        <h2>What you can do</h2>
        <ul>
            <li>Browse the available facilities and their details.</li>
            <li>Check open time slots and book in a few clicks.</li>
            <li>View and manage your bookings from your account.</li>
        </ul>

        <h2>Need help?</h2>
        <p>Visit our <a href="${pageContext.request.contextPath}/contact">Contact page</a>
           or read the <a href="${pageContext.request.contextPath}/policy">Booking Policy</a>.</p>
    </div>
</main>

<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
<jsp:include page="/WEB-INF/views/fragments/footer.jsp"/> <!--footer-->

</body>
</html>
