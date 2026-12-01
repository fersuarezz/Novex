<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="kpi" required="true" type="giis.ips.domain.model.dashboard.KpiKey" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%-- Icono de cada KPI en un cuadrado de color, como los de Ajustes: ayuda a relacionar su tarjeta y su gráfica.
     Un KPI nuevo sin icono propio sale con uno genérico en gris --%>
<c:choose>
    <c:when test="${kpi == 'REVENUE'}"><c:set var="icon" value="fa-euro-sign"/></c:when>
    <c:when test="${kpi == 'PASS_SALES'}"><c:set var="icon" value="fa-ticket"/></c:when>
    <c:when test="${kpi == 'PASS_USES'}"><c:set var="icon" value="fa-ticket"/></c:when>
    <c:when test="${kpi == 'COURSES'}"><c:set var="icon" value="fa-graduation-cap"/></c:when>
    <c:when test="${kpi == 'RENTALS'}"><c:set var="icon" value="fa-handshake"/></c:when>
    <c:when test="${kpi == 'FACILITY_USAGE'}"><c:set var="icon" value="fa-person-swimming"/></c:when>
    <c:when test="${kpi == 'INCIDENT_STATUS'}"><c:set var="icon" value="fa-triangle-exclamation"/></c:when>
    <c:when test="${kpi == 'INCIDENT_RESOLUTION_TIME'}"><c:set var="icon" value="fa-stopwatch"/></c:when>
    <c:otherwise><c:set var="icon" value="fa-chart-simple"/></c:otherwise>
</c:choose>
<span class="kpi-icon kpi-icon--${kpi}" aria-hidden="true"><i class="fa-solid ${icon}"></i></span>
