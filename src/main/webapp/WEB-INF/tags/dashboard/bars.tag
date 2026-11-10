<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="chart" required="true" type="giis.ips.domain.model.dashboard.ChartDto" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="d" tagdir="/WEB-INF/tags/dashboard" %>
<%-- Barras horizontales al estilo de «Tiempo de uso»: cada fila es un enlace a su vista de detalle.
     Los porcentajes se dibujan sobre 100, como una barra de progreso; las filas a cero quedan atenuadas --%>
<ul class="kpi-bars">
    <c:forEach var="point" items="${chart.points()}">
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
                    <span class="kpi-bars__fill" style="width: ${chart.barPercent(point)}%; --tone: var(--chart-${tone})"></span>
                </span>
            </${tagName}>
        </li>
    </c:forEach>
</ul>
