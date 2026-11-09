<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="value" required="false" type="java.math.BigDecimal" %>
<%@ attribute name="unit" required="true" type="giis.ips.domain.model.dashboard.KpiUnit" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%-- Cifra con el formato de su unidad; la unidad va aparte, más discreta que el número (como en Salud).
     Sin valor muestra una raya --%>
<c:choose>
    <c:when test="${empty value}"><span class="kpi-value" aria-label="<spring:message code='dashboard.noValue'/>">—</span></c:when>
    <c:when test="${unit == 'EUR'}"><span class="kpi-value"><fmt:formatNumber value="${value}" minFractionDigits="2" maxFractionDigits="2"/><span class="kpi-unit"><spring:message code="dashboard.unit.EUR"/></span></span></c:when>
    <c:when test="${unit == 'PERCENT'}"><span class="kpi-value"><fmt:formatNumber value="${value}" maxFractionDigits="0"/><span class="kpi-unit"><spring:message code="dashboard.unit.percent"/></span></span></c:when>
    <c:when test="${unit == 'DURATION'}">
        <c:set var="hours" value="${value.divideToIntegralValue(60).longValue()}"/>
        <c:set var="minutes" value="${value.remainder(60).longValue()}"/>
        <span class="kpi-value"><c:if test="${hours > 0}">${hours}<span class="kpi-unit"><spring:message code="dashboard.unit.hours"/></span></c:if><c:if test="${hours > 0 and minutes > 0}">&#32;</c:if><c:if test="${hours == 0 or minutes > 0}">${minutes}<span class="kpi-unit"><spring:message code="dashboard.unit.minutes"/></span></c:if></span>
    </c:when>
    <c:otherwise><span class="kpi-value"><fmt:formatNumber value="${value}" maxFractionDigits="1"/></span></c:otherwise>
</c:choose>
