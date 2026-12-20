<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />

<footer id="footer">
	<div class="container-fluid px-lg-5">
		<div class="row footer-row">
			<div class="col-md-4 footer-info">
		    	<p>Contact Us: Sport @ Campus</p>
		    	<p>Email: sport_campus@gmail.com</p>
		    	<p>Phone: +60 123456789</p>
		    	<p>© Sport @ Campus, 2026. All Rights Reserved.</p>
		    </div>
		    
			<div class="col-md-2 footer-links">
		     	<h2 class="footer-heading">Quick Links</h2>
		    	<ul>
		        	<li><a href="${ctx}/contact">Contact</a></li>
		        	<li><a href="${ctx}/faqs_public">FAQ</a></li>
		        	<li><a href="${ctx}/policy">Policy</a></li>
		       	</ul>
			</div>
		</div>
	</div>
</footer>