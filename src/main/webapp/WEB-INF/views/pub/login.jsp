<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="activePage" value="login" scope="request"/>
<% String ctx = request.getContextPath(); %>
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Login</title>
<link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0-alpha3/dist/css/bootstrap.min.css" rel="stylesheet">
<link rel="stylesheet" href="<%= ctx %>/css/header.css">
<link rel="stylesheet" href="<%= ctx %>/css/footer.css">
<link rel="stylesheet" href="<%= ctx %>/css/loginRegister.css">
</head>
<body class="auth-page d-flex flex-column min-vh-100">

<jsp:include page="/WEB-INF/views/fragments/header.jsp"/> <!--header-->

<main class="flex-grow-1 d-flex align-items-center justify-content-center px-3 py-5">
    <div class="auth-card">
        <h1 class="auth-title">Welcome back</h1>
        <p class="auth-subtitle">Log in to book your sport facilities.</p>

        <c:if test="${param.registered == '1'}">
            <div class="alert alert-success py-2" role="alert">Account created. Please log in.</div>
        </c:if>

        <c:if test="${not empty error}">
            <div class="alert alert-danger py-2" role="alert"><c:out value="${error}"/></div>
        </c:if>

        <form method="post" action="<%= ctx %>/login">
            <input type="hidden" name="next" value="<c:out value='${param.next}'/>">

            <div class="mb-3">
                <label for="email" class="form-label">Email</label>
                <input type="email" class="form-control" id="email" name="email"
                       value="<c:out value='${email}'/>" required autofocus>
            </div>

            <div class="mb-3">
                <label for="password" class="form-label">Password</label>
                <input type="password" class="form-control" id="password" name="password" required>
            </div>

            <button type="submit" class="btn btn-auth">Log in</button>
        </form>

        <p class="auth-footer-text">
            No account yet? <a href="<%= ctx %>/register">Register</a>
        </p>
    </div>
</main>

<jsp:include page="/WEB-INF/views/fragments/footer.jsp"/> <!--footer-->

<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
</body>
</html>