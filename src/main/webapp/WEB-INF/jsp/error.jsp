<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<t:layout titleKey="error.title">
	<section class="card error-page" role="alert">
		<div class="error-page__icon" aria-hidden="true">
			<i class="fa-solid fa-triangle-exclamation"></i>
		</div>
		<h1><spring:message code="error.title"/></h1>
		<p class="error-page__message"><c:out value="${mensaje}"/></p>
		<a class="btn btn-primary" href="<c:url value='/home'/>"><spring:message code="common.back"/></a>
	</section>
</t:layout>
