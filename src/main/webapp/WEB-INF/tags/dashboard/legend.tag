<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="chart" required="true" type="giis.ips.domain.model.dashboard.ChartDto" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="d" tagdir="/WEB-INF/tags/dashboard" %>
<%-- Leyenda enlazada con el total de cada punto o serie. Sin tono, cada uno toma el siguiente color de la serie --%>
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
