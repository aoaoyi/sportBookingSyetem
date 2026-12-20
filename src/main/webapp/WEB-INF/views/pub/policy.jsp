<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<% String ctx = request.getContextPath(); %>

<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>Policy</title>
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
        <h1>Booking Policy</h1>

        <h2>Who can book</h2>
        <p>Registered students and staff with a valid account.</p>

        <h2>Making a booking</h2>
        <ul>
            <li>Bookings are confirmed once the time slot is successfully reserved.</li>
            <li>Each slot can be booked by one user or group at a time.</li>
        </ul>

        <h2>Cancellations</h2>
        <p>Please cancel a booking you cannot attend so others can use the slot.
           Repeated no-shows may lead to booking restrictions.</p>

        <h2>Facility use</h2>
        <ul>
            <li>Arrive on time and leave the facility clean.</li>
            <li>Follow staff instructions and campus rules.</li>
        </ul>
    </div>
</main>

<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
<jsp:include page="/WEB-INF/views/fragments/footer.jsp"/> <!--footer-->

</body>
</html>
