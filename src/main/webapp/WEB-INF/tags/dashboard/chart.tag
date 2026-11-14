<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="chart" required="true" type="giis.ips.domain.model.dashboard.ChartDto" %>
<%@ attribute name="label" required="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="d" tagdir="/WEB-INF/tags/dashboard" %>
<%-- El dibujo de una gráfica según su tipo, o su estado vacío. Lo usan la tarjeta normal y la de comparación --%>
<c:choose>
    <c:when test="${chart.isEmpty()}">
        <p class="kpi-card__empty">
            <i class="fa-regular fa-chart-bar" aria-hidden="true"></i>
            <spring:message code="dashboard.chart.empty"/>
        </p>
    </c:when>
    <c:when test="${chart.type() == 'SEGMENTED'}">
        <d:segmented chart="${chart}" label="${label}"/>
    </c:when>
    <c:when test="${chart.type() == 'COLUMNS'}">
        <d:columns chart="${chart}" label="${label}"/>
    </c:when>
    <c:otherwise>
        <d:bars chart="${chart}"/>
    </c:otherwise>
</c:choose>
