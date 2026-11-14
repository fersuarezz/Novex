<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="filter" required="true" type="giis.ips.domain.model.dashboard.DashboardFilter" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%-- Nombre de un elemento comparado a partir de su filtro, de lo más concreto a lo más general: «Pista 1 · Bonos»,
     «Tenis · Cursillos», «Bonos»... Sin filtro es todo el club. Las instalaciones se buscan en el atributo
     de petición «facilities» --%>
<c:set var="label" value=""/>
<c:if test="${not empty filter.facilityId()}">
    <c:set var="label" value="${filter.facilityId()}"/>
    <c:forEach var="facility" items="${facilities}">
        <c:if test="${facility.id() == filter.facilityId()}"><c:set var="label" value="${facility.name()}"/></c:if>
    </c:forEach>
</c:if>
<c:if test="${empty filter.facilityId() and not empty filter.facilityType()}">
    <spring:message code="facility.list.filter.${filter.facilityType()}" text="${filter.facilityType()}" var="typeName"/>
    <c:set var="label" value="${typeName}"/>
</c:if>
<c:if test="${not empty filter.activity()}">
    <spring:message code="dashboard.activity.${filter.activity()}" var="activityName"/>
    <c:set var="label" value="${empty label ? activityName : (label += ' · ' += activityName)}"/>
</c:if>
<c:choose>
    <c:when test="${empty label}"><spring:message code="dashboard.compare.wholeClub"/></c:when>
    <c:otherwise><c:out value="${label}"/></c:otherwise>
</c:choose>
