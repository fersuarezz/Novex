<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="chart" required="true" type="giis.ips.domain.model.dashboard.ChartDto" %>
<%@ attribute name="point" required="true" type="giis.ips.domain.model.dashboard.ChartPointDto" %>
<%@ attribute name="scale" required="false" type="java.math.BigDecimal" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="d" tagdir="/WEB-INF/tags/dashboard" %>
<%-- Una fila de las barras horizontales: enlace a su vista de detalle si lo tiene; las filas a cero quedan atenuadas --%>
<c:set var="tone" value="${empty point.tone() ? 'PRIMARY' : point.tone()}"/>
<li>
    <c:choose>
        <c:when test="${not empty point.href()}"><c:set var="tagName" value="a"/></c:when>
        <c:otherwise><c:set var="tagName" value="div"/></c:otherwise>
    </c:choose>
    <${tagName} class="kpi-bars__row${tagName == 'a' ? ' kpi-bars__row--link' : ''}${point.value().signum() == 0 ? ' kpi-bars__row--zero' : ''}"
        <c:if test="${tagName == 'a'}">href="<c:url value='${point.href()}'/>"</c:if>>
        <span class="kpi-bars__label"><d:label point="${point}"/></span>
        <%-- Un curso lleno con gente esperando no es lo mismo que uno solo lleno: se dice cuántos esperan --%>
        <c:if test="${point.waitlist() > 0}">
            <span class="chip chip--warning kpi-bars__waitlist">
                <i class="fa-solid fa-user-clock" aria-hidden="true"></i>
                <spring:message code="dashboard.chart.waitlist" arguments="${point.waitlist()}"/>
            </span>
        </c:if>
        <span class="kpi-bars__value"><d:value value="${point.value()}" unit="${chart.unit()}"/></span>
        <c:if test="${tagName == 'a'}"><i class="fa-solid fa-chevron-right kpi-bars__chevron" aria-hidden="true"></i></c:if>
        <span class="kpi-bars__track" aria-hidden="true">
            <span class="kpi-bars__fill" style="width: ${chart.barPercentOn(point, scale)}%; --tone: var(--chart-${tone})"></span>
        </span>
    </${tagName}>
</li>
