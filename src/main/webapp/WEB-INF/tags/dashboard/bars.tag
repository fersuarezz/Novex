<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="chart" required="true" type="giis.ips.domain.model.dashboard.ChartDto" %>
<%@ attribute name="scale" required="false" type="java.math.BigDecimal" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="d" tagdir="/WEB-INF/tags/dashboard" %>
<%-- Barras horizontales al estilo de «Tiempo de uso»: cada fila es un enlace a su vista de detalle.
     Los porcentajes se dibujan sobre 100, como una barra de progreso.
     Como en «Tiempo de uso», se ven las primeras y el resto se despliega: una lista larga estiraba la tarjeta
     y dejaba en blanco la de al lado. Si solo sobra una, se enseña sin desplegable --%>
<c:set var="visible" value="5"/>
<c:set var="points" value="${chart.points()}"/>
<c:set var="folded" value="${fn:length(points) > visible + 1}"/>
<ul class="kpi-bars">
    <c:forEach var="point" items="${points}" end="${folded ? visible - 1 : fn:length(points)}">
        <d:bar-row chart="${chart}" point="${point}" scale="${scale}"/>
    </c:forEach>
</ul>
<c:if test="${folded}">
    <details class="kpi-bars__more">
        <summary class="kpi-bars__more-toggle">
            <span class="kpi-bars__more-show"><spring:message code="dashboard.chart.showMore" arguments="${fn:length(points) - visible}"/></span>
            <span class="kpi-bars__more-hide"><spring:message code="dashboard.chart.showLess"/></span>
            <i class="fa-solid fa-chevron-down kpi-bars__more-chevron" aria-hidden="true"></i>
        </summary>
        <ul class="kpi-bars">
            <c:forEach var="point" items="${points}" begin="${visible}">
                <d:bar-row chart="${chart}" point="${point}" scale="${scale}"/>
            </c:forEach>
        </ul>
    </details>
</c:if>
