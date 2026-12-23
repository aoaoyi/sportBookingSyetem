<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />

<header>
    <nav class="navbar navbar-expand-lg navbar-dark">
        <div class="container-fluid px-lg-5">
            <a class="navbar-brand logo" href="${ctx}/admin">
                <span>Booking Admin</span>
            </a>

            <button class="navbar-toggler" type="button" data-bs-toggle="collapse" data-bs-target="#mainNavbar" aria-controls="mainNavbar" aria-expanded="false" aria-label="Toggle navigation">
                <span class="navbar-toggler-icon"></span>
            </button>

            <div class="collapse navbar-collapse" id="mainNavbar">
                <div class="nav-links ms-auto">
                    <a href="${ctx}/admin" class="${activePage == 'dashboard' ? 'active' : ''}">Dashboard</a>
                    <%-- The dashboard already links to every page with its tiles, so its header stays short --%>
                    <c:if test="${activePage != 'dashboard'}">
                    <a href="${ctx}/admin/bookings" class="${activePage == 'bookings' ? 'active' : ''}">Bookings</a>
                    <a href="${ctx}/admin/facilities" class="${activePage == 'facilities' ? 'active' : ''}">Facilities</a>
                    <a href="${ctx}/admin/equipment" class="${activePage == 'equipment' ? 'active' : ''}">Equipment</a>
                    <a href="${ctx}/admin/timeslots" class="${activePage == 'timeslots' ? 'active' : ''}">Timeslots</a>

                    <div class="dropdown more-menu">
                    	<a href="#" id="moreMenu" role="button" class="dropdown-toggle ${activePage == 'faqs' or activePage == 'announcements' or activePage == 'reviews' or activePage == 'categories' ? 'active' : ''}" data-bs-toggle="dropdown" aria-expanded="false">More</a>
						<div class="dropdown-menu dropdown-menu-end nav-links-panel" aria-labelledby="moreMenu">
							<a href="${ctx}/admin/announcements" class="${activePage == 'announcements' ? 'active' : ''}">Announcements</a>
							<a href="${ctx}/admin/faqs" class="${activePage == 'faqs' ? 'active' : ''}">FAQs</a>
							<a href="${ctx}/admin/reviews" class="${activePage == 'reviews' ? 'active' : ''}">Reviews</a>
						<a href="${ctx}/admin/categories" class="${activePage == 'categories' ? 'active' : ''}">Categories</a>
						</div>
					</div>
                    </c:if>

                    <a href="${ctx}/logout">Logout</a>
                    
                </div>
            </div>
        </div>
    </nav>
</header>