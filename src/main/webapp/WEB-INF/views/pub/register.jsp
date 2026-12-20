<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<% String ctx = request.getContextPath(); %>
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Register</title>
<link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0-alpha3/dist/css/bootstrap.min.css" rel="stylesheet">
<link rel="stylesheet" href="<%= ctx %>/css/header.css">
<link rel="stylesheet" href="<%= ctx %>/css/footer.css">
<link rel="stylesheet" href="<%= ctx %>/css/loginRegister.css">
</head>
<body class="auth-page d-flex flex-column min-vh-100">

<jsp:include page="/WEB-INF/views/fragments/header.jsp"/> <!--header-->

<main class="flex-grow-1 d-flex align-items-center justify-content-center px-3 py-5">
    <div class="auth-card wide">
        <h1 class="auth-title">Create an account</h1>
        <p class="auth-subtitle">Register with your details to start booking.</p>

        <c:if test="${not empty error}">
            <div class="alert alert-danger py-2" role="alert"><c:out value="${error}"/></div>
        </c:if>

        <form method="post" action="<%= ctx %>/register">
            <div class="mb-3">
                <label for="fullName" class="form-label">Full name</label>
                <input type="text" class="form-control" id="fullName" name="fullName" maxlength="100" value="<c:out value='${fullName}'/>" required autofocus>
            </div>

            <div class="mb-3">
                <label for="email" class="form-label">Email</label>
                <input type="email" class="form-control" id="email" name="email" value="<c:out value='${email}'/>" required>
            </div>

            <div class="row">
                <div class="col-md-6 mb-3">
                    <label for="phone" class="form-label">Phone number</label>
                    <input type="tel" class="form-control" id="phone" name="phone" maxlength="20" value="<c:out value='${phone}'/>" required>
                </div>
                <div class="col-md-6 mb-3">
                    <label for="studentId" class="form-label">Student/Staff ID</label>
                    <input type="text" class="form-control" id="studentId" name="studentId" maxlength="20" value="<c:out value='${studentId}'/>" required>
                </div>
            </div>

            <div class="row">
                <div class="col-md-6 mb-3">
                    <label for="password" class="form-label">Password</label>
                    <input type="password" class="form-control" id="password" name="password" required>
                    <div class="form-text">At least 8 characters.</div>
                </div>
                <div class="col-md-6 mb-3">
                    <label for="confirmPassword" class="form-label">Confirm password</label>
                    <input type="password" class="form-control" id="confirmPassword" name="confirmPassword" required>
                </div>
            </div>

            <button type="submit" class="btn btn-auth">Register</button>
        </form>

        <p class="auth-footer-text">
            Already have an account? <a href="<%= ctx %>/login">Log in</a>
        </p>
    </div>
</main>

<jsp:include page="/WEB-INF/views/fragments/footer.jsp"/> <!--footer-->

<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
</body>
</html>
