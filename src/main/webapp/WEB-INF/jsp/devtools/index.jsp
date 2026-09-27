<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<t:layout titleKey="devtools.titulo">
    <h1><spring:message code="devtools.titulo"/></h1>

    <c:if test="${not empty mensaje}">
        <t:alert tipo="${tipo}" mensaje="${mensaje}" toast="true"/>
    </c:if>

    <div class="actions">
        <form method="post" action="<c:url value='/dev-tools/reset'/>">
            <button type="submit" class="btn">
                <spring:message code="devtools.reset"/>
            </button>
        </form>

        <form method="post" action="<c:url value='/dev-tools/load'/>">
            <button type="submit" class="btn btn-primary">
                <spring:message code="devtools.load"/>
            </button>
        </form>
    </div>

</t:layout>
