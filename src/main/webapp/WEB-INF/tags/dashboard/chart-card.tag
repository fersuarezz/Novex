<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="kpi" required="true" type="giis.ips.domain.model.dashboard.KpiDto" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="d" tagdir="/WEB-INF/tags/dashboard" %>
<%-- Tarjeta genérica con la gráfica de un KPI: cada elemento enlaza a su vista. No sabe qué KPI pinta --%>
<spring:message code="dashboard.kpi.${kpi.key()}.chart" var="title"/>
<section class="card kpi-card" aria-labelledby="chart-${kpi.key()}">
    <header class="kpi-card__header">
        <h3 class="card-title" id="chart-${kpi.key()}">${title}</h3>
        <c:if test="${not empty kpi.chart().bucket()}">
            <span class="kpi-card__hint"><spring:message code="dashboard.chart.bucket.${kpi.chart().bucket()}"/></span>
        </c:if>
    </header>

    <c:choose>
        <c:when test="${kpi.chart().isEmpty()}">
            <p class="kpi-card__empty">
                <i class="fa-regular fa-chart-bar" aria-hidden="true"></i>
                <spring:message code="dashboard.chart.empty"/>
            </p>
        </c:when>
        <c:when test="${kpi.chart().type() == 'DOUGHNUT'}">
            <d:donut chart="${kpi.chart()}" label="${title}"/>
        </c:when>
        <c:when test="${kpi.chart().type() == 'COLUMNS'}">
            <d:columns chart="${kpi.chart()}" label="${title}"/>
        </c:when>
        <c:otherwise>
            <d:bars chart="${kpi.chart()}"/>
        </c:otherwise>
    </c:choose>
</section>
