<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<% String ctx = request.getContextPath(); %>

<!DOCTYPE html>
<html>
	<head>
	    <meta charset="UTF-8">
	    <meta name="viewport" content="width=device-width, initial-scale=1.0">
	    <title>Facilities</title>
		
		<link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0-alpha3/dist/css/bootstrap.min.css" rel="stylesheet">
	    <link rel="stylesheet" href="<%= ctx %>/css/header.css">
	    <link rel="stylesheet" href="<%= ctx %>/css/footer.css">
	    <link rel="stylesheet" href="<%= ctx %>/css/facilities.css">
	</head>

<body>

<jsp:include page="/WEB-INF/views/fragments/header.jsp"/>

<main class="facilities-page">
    <div class="facilities-layout">
        <aside class="facility-sidebar">
            <h1>Categories</h1>
            
            <div class="category-list">
			    <c:forEach var="category" items="${categories}" varStatus="status">
			        <div class="category-item">
			            <button type="button" class="category-toggle">
			                <span class="category-number">
        						<fmt:formatNumber value="${status.count}" pattern="00"/>
    						</span>
						    <span class="category-name">
						        <c:out value="${category.name}"/>
						    </span>
			            </button>
			            
			            <div class="category-facilities">
			                <c:forEach var="facility" items="${facilities}">
			                    <c:if test="${facility.category.categoryId == category.categoryId}">
			                        <button type="button" class="sidebar-facility-button"
			                        data-facility-id="${facility.facilityId}">
									    <c:out value="${facility.name}"/>
									</button>
			                    </c:if>
			                </c:forEach>			
			            </div>
			        </div>
			    </c:forEach>
			</div>

			<div class="facility-booking-access">
			    <a href="<%= ctx %>/availability" class="home-booking-button">Book Now</a>
			</div>
        </aside>
        
        <section class="facility-content">
            <section class="facility-grid">
                <c:forEach var="facility" items="${facilities}">
	                <article class="facility-card"
			         data-facility-id="${facility.facilityId}"
			         data-category-id="${facility.category.categoryId}"
			         data-name="<c:out value='${facility.name}'/>"
			         data-image="<%= ctx %>/<c:out value='${facility.graph}'/>"
			         data-description="<c:out value='${facility.description}'/>"
			         data-status="${facility.status}"
			         data-location="<c:out value='${facility.location}'/>"
			         data-capacity="${facility.capacity}"
			         data-open-time="${facility.openTime}"
			         data-close-time="${facility.closeTime}"
			         data-rate="${facility.ratePerHour}"
			         data-rules="<c:out value='${facility.facilityRules}'/>">
                 
                        <div class="facility-image">
                            <img src="<%= ctx %>/<c:out value='${facility.graph}'/>"
                                alt="<c:out value='${facility.name}'/>">
                        </div>
                        
                        <div class="facility-equipment" hidden>
						    <c:forEach var="equipment" items="${equipmentByFacility[facility.facilityId]}">
					            <div class="equipment-item">
				                    <h4><c:out value="${equipment.name}"/></h4>
				                    <p>RM <fmt:formatNumber value="${equipment.unitFee}" minFractionDigits="2"/></p>
				            	</div>
						    </c:forEach>
						</div>
                    </article>
                </c:forEach>
        	</section>
        	
        	<section class="facility-reviews">
			    <h1>Ratings & Reviews</h1>
			    <c:forEach var="facility" items="${facilities}">
			        <div class="facility-review-group">
			        	<c:if test="${not empty reviewAverages[facility.name]}">
			            	<h3><c:out value="${facility.name}"/></h3>
			                <p class="review-average">
			                    Average Rating:
			                    <fmt:formatNumber value="${reviewAverages[facility.name][1]}" maxFractionDigits="1"/>/5
			                    (<fmt:formatNumber value="${reviewAverages[facility.name][0]}" maxFractionDigits="0"/> reviews)
			                </p>
			            </c:if>
			            
			            <c:set var="hasReview" value="false"/>
			            <c:forEach var="review" items="${reviews}">
			                <c:if test="${review.facility.facilityId==facility.facilityId}">
			                    <c:set var="hasReview" value="true"/>
			                    <div class="review-card">
			                        <div class="review-rating">
			                            <c:forEach begin="1" end="5" var="star">
			                                <c:choose>
			                                    <c:when test="${star <= review.rating}">
			                                        <span class="star-filled">★</span>
			                                    </c:when>
			                                    <c:otherwise>
			                                        <span class="star-empty">★</span>
			                                    </c:otherwise>
			                                </c:choose>
			                            </c:forEach>
			                        </div>
			
			                        <p class="review-comment">
			                            <c:out value="${review.comment}"/>
			                        </p>
			                    </div>
			                </c:if>
			            </c:forEach>
			        </div>
			    </c:forEach>
			</section>
    	</section>
    </div>
    
    <div class="facility-overlay" id="facilityOverlay">
	    <button type="button" class="overlay-close" id="overlayClose">×</button>
	
	    <div class="overlay-content">
	        <div class="overlay-image">
	            <img id="overlayImage" src="" alt="">
	        </div>
	        
	        <div class="overlay-details">
		        <div class="overlay-heading">
				    <h1 id="overlayName"></h1>
				    <div id="overlayStatus"></div>
				</div>
			
				<p id="overlayDescription" class="overlay-description"></p>
				<div class="facility-details">
				    <p>
				        <span>Location</span>
				        <span id="overlayLocation"></span>
				    </p>
				    <p>
				        <span>Capacity</span>
				        <span id="overlayCapacity"></span>
				    </p>
				    <p>
				        <span>Operating Hours</span>
				        <span id="overlayHours"></span>
				    </p>
				    <p>
				        <span>Rate per Hour</span>
				        <span id="overlayRate"></span>
				    </p>
				</div>
				
				<div class="facility-rules">
				    <h3>Facility Rules</h3>
				    <p id="overlayRules"></p>
				</div>
				
				<div class="equipment-rental">
				    <h3>Optional Equipment Rental</h3>
				    <div id="overlayEquipment"></div>
				</div>
			</div>
	    </div>
	</div>
</main>

<script src="<%= ctx %>/js/facilities.js"></script>
<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
<jsp:include page="/WEB-INF/views/fragments/footer.jsp"/>

</body>
</html>
