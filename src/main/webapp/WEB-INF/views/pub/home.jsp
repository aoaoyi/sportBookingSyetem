<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="activePage" value="home" scope="request"/>
<% String ctx = request.getContextPath(); %>

<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>Home</title>
<link
	href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0-alpha3/dist/css/bootstrap.min.css"
	rel="stylesheet">
<link rel="stylesheet" href="<%= ctx %>/css/header.css">
<link rel="stylesheet" href="<%= ctx %>/css/footer.css">
</head>
<body>

<jsp:include page="/WEB-INF/views/fragments/header.jsp"/> <!--header-->

<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>

	<h1>Home</h1>
	
<jsp:include page="/WEB-INF/views/fragments/footer.jsp"/> <!--footer-->

</body>
</html>