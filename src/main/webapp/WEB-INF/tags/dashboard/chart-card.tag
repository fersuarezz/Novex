<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="kpi" required="true" type="giis.ips.domain.model.dashboard.KpiDto" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="d" tagdir="/WEB-INF/tags/dashboard" %>
<%-- Tarjeta genérica con la gráfica de un KPI: cada elemento enlaza a su vista. No sabe qué KPI pinta.
     Las gráficas en el tiempo ocupan toda la fila: necesitan anchura para que se lean los días --%>
<spring:message code="dashboard.kpi.${kpi.key()}.chart" var="title"/>
<c:set var="chart" value="${kpi.chart()}"/>
<section class="card kpi-card${chart.type() == 'COLUMNS' ? ' kpi-card--wide' : ''}" aria-labelledby="chart-${kpi.key()}">
    <header class="kpi-card__header">
        <h3 class="kpi-card__title" id="chart-${kpi.key()}"><d:kpi-icon kpi="${kpi.key()}"/>${title}</h3>
        <c:if test="${not empty chart.bucket()}">
            <span class="kpi-card__hint"><spring:message code="dashboard.chart.bucket.${chart.bucket()}"/></span>
        </c:if>
    </header>

    <c:choose>
        <c:when test="${chart.isEmpty()}">
            <p class="kpi-card__empty">
                <i class="fa-regular fa-chart-bar" aria-hidden="true"></i>
                <spring:message code="dashboard.chart.empty"/>
            </p>
        </c:when>
        <c:when test="${chart.type() == 'SEGMENTED'}">
            <d:segmented chart="${chart}" label="${title}"/>
        </c:when>
        <c:when test="${chart.type() == 'COLUMNS'}">
            <d:columns chart="${chart}" label="${title}"/>
        </c:when>
        <c:otherwise>
            <d:bars chart="${chart}"/>
        </c:otherwise>
    </c:choose>
</section>
