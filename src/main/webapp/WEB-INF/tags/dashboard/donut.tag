<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="chart" required="true" type="giis.ips.domain.model.dashboard.ChartDto" %>
<%@ attribute name="label" required="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="d" tagdir="/WEB-INF/tags/dashboard" %>
<%-- Anillo dibujado con conic-gradient y leyenda enlazada (como el almacenamiento de iOS).
     Sin tono, cada sector toma el siguiente color de la serie --%>
<c:set var="start" value="${0}"/>
<c:set var="gradient" value=""/>
<c:forEach var="point" items="${chart.points()}" varStatus="s">
    <c:set var="color" value="var(--chart-${empty point.tone() ? ('series-' += (s.index % 6)) : point.tone()})"/>
    <c:set var="end" value="${s.last ? 100 : start + chart.percentOfTotal(point)}"/>
    <c:set var="gradient" value="${gradient}${s.first ? '' : ', '}${color} ${start}% ${end}%"/>
    <c:set var="start" value="${end}"/>
</c:forEach>
<div class="kpi-donut">
    <div class="kpi-donut__ring" role="img" aria-label="${label}" style="background: conic-gradient(${gradient})"></div>
    <ul class="kpi-legend">
        <c:forEach var="point" items="${chart.points()}" varStatus="s">
            <c:set var="color" value="var(--chart-${empty point.tone() ? ('series-' += (s.index % 6)) : point.tone()})"/>
            <li>
                <c:choose>
                    <c:when test="${not empty point.href()}"><c:set var="tagName" value="a"/></c:when>
                    <c:otherwise><c:set var="tagName" value="div"/></c:otherwise>
                </c:choose>
                <${tagName} class="kpi-legend__row${tagName == 'a' ? ' kpi-legend__row--link' : ''}"
                    <c:if test="${tagName == 'a'}">href="<c:url value='${point.href()}'/>"</c:if>>
                    <span class="kpi-legend__swatch" style="--tone: ${color}" aria-hidden="true"></span>
                    <span class="kpi-legend__label"><d:label point="${point}"/></span>
                    <span class="kpi-legend__value"><d:value value="${point.value()}" unit="${chart.unit()}"/></span>
                    <c:if test="${tagName == 'a'}"><i class="fa-solid fa-chevron-right kpi-legend__chevron" aria-hidden="true"></i></c:if>
                </${tagName}>
            </li>
        </c:forEach>
    </ul>
</div>
