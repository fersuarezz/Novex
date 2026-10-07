<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<t:layout titleKey="app.titulo">
	<c:if test="${not empty mensajeOk}">
		<t:alert tipo="ok" mensaje="${mensajeOk}" toast="true"/>
	</c:if>

	<h1><spring:message code="app.titulo"/></h1>
</t:layout>