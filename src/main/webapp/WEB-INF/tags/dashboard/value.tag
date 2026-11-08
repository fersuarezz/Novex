<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="value" required="false" type="java.math.BigDecimal" %>
<%@ attribute name="unit" required="true" type="giis.ips.domain.model.dashboard.KpiUnit" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%-- Cifra con el formato de su unidad; sin valor muestra una raya --%>
<c:choose>
    <c:when test="${empty value}"><span aria-label="<spring:message code='dashboard.noValue'/>">—</span></c:when>
    <c:when test="${unit == 'EUR'}"><fmt:formatNumber value="${value}" minFractionDigits="2" maxFractionDigits="2"/>&nbsp;<spring:message code="dashboard.unit.EUR"/></c:when>
    <c:when test="${unit == 'PERCENT'}"><spring:message code="dashboard.unit.percent" arguments="${value}"/></c:when>
    <c:when test="${unit == 'DURATION'}">
        <c:set var="hours" value="${value.divideToIntegralValue(60).longValue()}"/>
        <c:set var="minutes" value="${value.remainder(60).longValue()}"/>
        <c:choose>
            <c:when test="${hours == 0}"><spring:message code="dashboard.unit.minutes" arguments="${minutes}"/></c:when>
            <c:when test="${minutes == 0}"><spring:message code="dashboard.unit.hours" arguments="${hours}"/></c:when>
            <c:otherwise><spring:message code="dashboard.unit.hoursMinutes" arguments="${hours},${minutes}"/></c:otherwise>
        </c:choose>
    </c:when>
    <c:otherwise><fmt:formatNumber value="${value}" maxFractionDigits="1"/></c:otherwise>
</c:choose>
