<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="comparison" required="true" type="giis.ips.domain.model.dashboard.ComparisonDto" %>
<%@ attribute name="key" required="true" type="giis.ips.domain.model.dashboard.KpiKey" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="d" tagdir="/WEB-INF/tags/dashboard" %>
<%-- Las cifras de un KPI para todos los elementos comparados: una fila por elemento, con su color, y una columna por
     cifra, la primera destacada. Así la tarjeta mantiene su anchura con 2 o con 6 elementos. Si un KPI no aplica a un
     elemento (las incidencias no son de los bonos) o falló, rayita --%>
<spring:message code="dashboard.kpi.${key}.title" var="title"/>
<section class="card kpi-card kpi-card--compare" aria-labelledby="compare-${key}">
    <header class="kpi-card__header">
        <h3 class="kpi-card__title" id="compare-${key}"><d:kpi-icon kpi="${key}"/>${title}</h3>
    </header>
    <div class="compare-table__scroll">
        <table class="compare-table">
            <thead>
                <tr>
                    <td></td>
                    <c:forEach var="labelKey" items="${comparison.metricLabelKeys(key)}">
                        <th scope="col"><spring:message code="${labelKey}"/></th>
                    </c:forEach>
                </tr>
            </thead>
            <tbody>
                <c:forEach var="series" items="${comparison.series()}" varStatus="s">
                    <tr>
                        <th scope="row">
                            <span class="kpi-legend__swatch" style="--tone: var(--chart-series-${s.index})" aria-hidden="true"></span>
                            <d:series-label series="${series}" byPeriod="${rows.dimension() == 'PERIOD'}"/>
                        </th>
                        <c:forEach var="labelKey" items="${comparison.metricLabelKeys(key)}">
                            <c:set var="metric" value="${series.metric(key, labelKey)}"/>
                            <td>
                                <c:choose>
                                    <c:when test="${empty metric}"><span class="compare-table__na" title="<spring:message code='dashboard.compare.notApplicable'/>">&mdash;</span></c:when>
                                    <c:otherwise><d:value value="${metric.value()}" unit="${metric.unit()}"/></c:otherwise>
                                </c:choose>
                            </td>
                        </c:forEach>
                    </tr>
                </c:forEach>
            </tbody>
        </table>
    </div>
</section>
