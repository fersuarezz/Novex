<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="comparison" required="true" type="giis.ips.domain.model.dashboard.ComparisonDto" %>
<%@ attribute name="key" required="true" type="giis.ips.domain.model.dashboard.KpiKey" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="d" tagdir="/WEB-INF/tags/dashboard" %>
<%-- La gráfica de un KPI de cada elemento comparado, una al lado de otra. Todas comparten la escala del mayor valor,
     para que una serie pequeña no parezca tan grande como una enorme; el color del elemento solo rotula su cabecera --%>
<spring:message code="dashboard.kpi.${key}.chart" var="title"/>
<section class="card kpi-card kpi-card--wide" aria-labelledby="compare-chart-${key}">
    <header class="kpi-card__header">
        <h3 class="kpi-card__title" id="compare-chart-${key}"><d:kpi-icon kpi="${key}"/>${title}</h3>
        <c:if test="${comparison.sharedScale(key).signum() > 0}">
            <span class="compare-charts__scale" title="<spring:message code='dashboard.compare.sameScale.hint'/>">
                <i class="fa-solid fa-ruler-horizontal" aria-hidden="true"></i>
                <spring:message code="dashboard.compare.sameScale"/>
            </span>
        </c:if>
    </header>
    <c:set var="scale" value="${comparison.sharedScale(key)}"/>
    <div class="compare-charts">
        <c:forEach var="series" items="${comparison.series()}" varStatus="s">
            <c:set var="kpi" value="${series.kpi(key)}"/>
            <div class="compare-charts__item">
                <h4 class="compare-charts__title">
                    <span class="kpi-legend__swatch" style="--tone: var(--chart-series-${s.index})" aria-hidden="true"></span>
                    <d:series-label series="${series}" byPeriod="${rows.dimension() == 'PERIOD'}"/>
                </h4>
                <c:choose>
                    <c:when test="${empty kpi or empty kpi.chart()}">
                        <p class="kpi-card__empty"><spring:message code="dashboard.compare.notApplicable"/></p>
                    </c:when>
                    <c:otherwise><d:chart chart="${kpi.chart()}" label="${title}" scale="${scale}"/></c:otherwise>
                </c:choose>
            </div>
        </c:forEach>
    </div>
</section>
