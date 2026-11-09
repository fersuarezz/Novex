<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="kpi" required="true" type="giis.ips.domain.model.dashboard.KpiDto" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="d" tagdir="/WEB-INF/tags/dashboard" %>
<%-- Tarjeta genérica con las cifras de un KPI y el enlace a su detalle. No sabe qué KPI pinta --%>
<spring:message code="dashboard.kpi.${kpi.key()}.title" var="title"/>
<section class="card kpi-card kpi-card--tile" aria-labelledby="kpi-${kpi.key()}">
    <header class="kpi-card__header">
        <h3 class="kpi-card__title" id="kpi-${kpi.key()}"><d:kpi-icon kpi="${kpi.key()}"/>${title}</h3>
        <c:if test="${not empty kpi.detailPath()}">
            <a class="kpi-card__more" href="<c:url value='${kpi.detailPath()}'/>">
                <spring:message code="dashboard.detail"/><span class="visually-hidden">: ${title}</span>
                <i class="fa-solid fa-chevron-right" aria-hidden="true"></i>
            </a>
        </c:if>
    </header>

    <c:choose>
        <c:when test="${kpi.unavailable()}">
            <p class="kpi-card__empty" role="status">
                <i class="fa-solid fa-triangle-exclamation" aria-hidden="true"></i>
                <spring:message code="dashboard.unavailable"/>
            </p>
        </c:when>
        <c:otherwise>
            <dl class="kpi-metrics">
                <c:forEach var="metric" items="${kpi.metrics()}" varStatus="s">
                    <div class="kpi-metric${s.first ? ' kpi-metric--primary' : ''}">
                        <dt class="kpi-metric__label"><spring:message code="${metric.labelKey()}"/></dt>
                        <dd class="kpi-metric__value"><d:value value="${metric.value()}" unit="${metric.unit()}"/></dd>
                    </div>
                </c:forEach>
            </dl>
        </c:otherwise>
    </c:choose>
</section>
