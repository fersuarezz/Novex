<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<t:layout titleKey="error.title">
	<div class="page-header">
		<h1><spring:message code="error.title"/></h1>
	</div>
	<t:alert tipo="error" mensaje="${mensaje}" />
	<a class="btn btn-primary" href="<c:url value='/home'/>"><spring:message code="common.back"/></a>
</t:layout>