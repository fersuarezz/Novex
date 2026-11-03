<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="kpi" required="true" type="giis.ips.domain.model.dashboard.KpiDto" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="d" tagdir="/WEB-INF/tags/dashboard" %>
<%-- Tarjeta genérica de un KPI: cifras destacadas, gráfico y enlace a su detalle. No sabe qué KPI pinta --%>
<spring:message code="dashboard.kpi.${kpi.key()}.title" var="title"/>
<section class="card kpi-card" aria-labelledby="kpi-${kpi.key()}">
    <header class="kpi-card__header">
        <h2 class="card-title" id="kpi-${kpi.key()}">${title}</h2>
        <c:if test="${not empty kpi.detailPath()}">
            <a class="kpi-card__more" href="<c:url value='${kpi.detailPath()}'/>">
                <spring:message code="dashboard.detail"/><span class="visually-hidden">: ${title}</span>
                <i class="fa-solid fa-chevron-right" aria-hidden="true"></i>
            </a>
        </c:if>
    </header>

    <c:if test="${kpi.unavailable()}">
        <p class="kpi-card__empty" role="status">
            <i class="fa-solid fa-triangle-exclamation" aria-hidden="true"></i>
            <spring:message code="dashboard.unavailable"/>
        </p>
    </c:if>

    <dl class="kpi-metrics">
        <c:forEach var="metric" items="${kpi.metrics()}" varStatus="s">
            <div class="kpi-metric${s.first ? ' kpi-metric--primary' : ''}">
                <dt class="kpi-metric__label"><spring:message code="${metric.labelKey()}"/></dt>
                <dd class="kpi-metric__value"><d:value value="${metric.value()}" unit="${metric.unit()}"/></dd>
            </div>
        </c:forEach>
    </dl>

    <c:if test="${not empty kpi.chart()}">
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
            <c:otherwise>
                <d:bars chart="${kpi.chart()}"/>
            </c:otherwise>
        </c:choose>
    </c:if>
</section>
