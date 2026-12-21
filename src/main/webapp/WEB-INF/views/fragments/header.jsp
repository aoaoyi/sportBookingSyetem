<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />

<header>
    <nav class="navbar navbar-expand-lg navbar-dark">
        <div class="container-fluid px-lg-5">
            <a class="navbar-brand logo" href="${ctx}/home">
                <img src="${ctx}/images/logo.png" alt="SportBooking Logo">
                <span>Campus Sport Booking</span>
            </a>

            <button class="navbar-toggler" type="button" data-bs-toggle="collapse" data-bs-target="#mainNavbar" aria-controls="mainNavbar" aria-expanded="false" aria-label="Toggle navigation">
                <span class="navbar-toggler-icon"></span>
            </button>

            <div class="collapse navbar-collapse" id="mainNavbar">
                <div class="nav-links ms-auto">
                    <a href="${ctx}/home" class="${activePage == 'home' ? 'active' : ''}">Home</a>
                    <a href="${ctx}/facilities" class="${activePage == 'details' ? 'active' : ''}">Facilities</a>
                    <a href="${ctx}/availability" class="${activePage == 'booking' ? 'active' : ''}">Booking</a>
                    <c:if test="${not empty sessionScope.userId and sessionScope.role != 'ADMIN'}">
                        <a href="${ctx}/my-bookings" class="${activePage == 'mybookings' ? 'active' : ''}">My Bookings</a>
                    </c:if>
                    <a href="${ctx}/about" class="${activePage == 'about' ? 'active' : ''}">About</a>

                    <c:choose>
                        <c:when test="${empty sessionScope.userId}">
                            <a href="${ctx}/login" class="${activePage == 'login' ? 'active' : ''}">Login</a>
                        </c:when>
                        <c:otherwise>
                            <a href="${ctx}/logout">Logout</a>
                        </c:otherwise>
                    </c:choose>
                    
                    <c:if test="${sessionScope.role == 'ADMIN'}">
    					<a href="${ctx}/admin">Admin</a>
					</c:if>
                </div>
            </div>
        </div>
    </nav>
</header>