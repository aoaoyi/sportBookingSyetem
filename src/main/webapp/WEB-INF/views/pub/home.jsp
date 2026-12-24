<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="activePage" value="home" scope="request"/>
<% String ctx = request.getContextPath(); %>

<!DOCTYPE html>
<html>
	<head>
	    <meta charset="UTF-8">
	    <meta name="viewport" content="width=device-width, initial-scale=1.0">
	    <title>Home</title>
		
		<link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0-alpha3/dist/css/bootstrap.min.css" rel="stylesheet">
	    <link rel="stylesheet" href="<%= ctx %>/css/header.css">
	    <link rel="stylesheet" href="<%= ctx %>/css/footer.css">
	    <link rel="stylesheet" href="<%= ctx %>/css/home.css">
	</head>


<body>

<jsp:include page="/WEB-INF/views/fragments/header.jsp"/> <!--header-->

<section class="home-banner">
    <img src="${pageContext.request.contextPath}/images/home.png" alt="Sport @ Campus Homepage Banner">
</section>

<main class="home-main">
    <section class="home-facility-carousel">
        <div class="carousel-viewport" id="facilityCarousel">
            <div class="carousel-track" id="carouselTrack">
                <c:forEach var="facility" items="${facilities}">
                    <a class="carousel-card" href="${pageContext.request.contextPath}/facilities">
                        <div class="carousel-image">
                            <img src="${pageContext.request.contextPath}/${facility.graph}"
                                alt="<c:out value='${facility.name}'/>">
                        
	                        <div class="facility-hover-info">
							    <div class="hover-detail">
								    <strong>Location</strong>
								    <span>
								        <c:out value="${facility.location}"/>
								    </span>
								    
								    <strong>Operating Hours</strong>
								    <span>
								        <c:out value="${facility.openTime}"/> - <c:out value="${facility.closeTime}"/>
								    </span>
								</div>
								
								<div class="hover-rules">
								    <strong>*</strong>
								    <c:out value="${facility.facilityRules}"/>
								</div>
							</div>
                       </div>
                       
                       <div class="facility-caption">
                            <c:out value="${facility.name}"/>
                        </div>
                    </a>
                </c:forEach>
            </div>
        </div>
    </section>
    
    <section class="home-announcements">
        <h2>Announcements</h2>
        <c:choose>
            <c:when test="${not empty announcements}">
                <div class="announcement-list">
                    <c:forEach var="announcement" items="${announcements}">
                        <article class="announcement-card">
                            <h3><c:out value="${announcement.title}"/></h3>
                            <c:if test="${not empty announcement.facility}">
                                <p class="announcement-facility">Facility:
                                    <c:out value="${announcement.facility.name}"/>
                                </p>
                            </c:if>

                            <p class="announcement-content"><c:out value="${announcement.content}"/></p>
                            <p class="announcement-date"><c:out value="${announcement.startDate}"/> - <c:out value="${announcement.endDate}"/></p>
                        </article>
                    </c:forEach>
                </div>
            </c:when>

            <c:otherwise>
                <p>No current announcements.</p>
            </c:otherwise>
        </c:choose>
    </section>

    <section class="home-booking-access">
        <a href="<%= ctx %>/availability" class="home-booking-button">Book Now</a>
    </section>
</main>

<script src="<%= ctx %>/js/home.js"></script>
<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
<jsp:include page="/WEB-INF/views/fragments/footer.jsp"/> <!--footer-->

</body>
</html>
