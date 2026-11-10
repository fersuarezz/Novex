<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="chart" required="true" type="giis.ips.domain.model.dashboard.ChartDto" %>
<%@ attribute name="label" required="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="d" tagdir="/WEB-INF/tags/dashboard" %>
<%-- Una barra repartida entre los puntos, como el almacenamiento de iOS, con la leyenda enlazada debajo.
     Se compara mejor por longitud que por ángulos. Sin tono, cada tramo toma el siguiente color de la serie --%>
<div class="kpi-segmented">
    <div class="kpi-segmented__bar" role="img" aria-label="${label}">
        <c:forEach var="point" items="${chart.points()}" varStatus="s">
            <c:if test="${point.value().signum() > 0}">
                <span class="kpi-segmented__segment"
                      style="flex-grow: ${point.value()}; --tone: var(--chart-${empty point.tone() ? ('series-' += (s.index % 6)) : point.tone()})"></span>
            </c:if>
        </c:forEach>
    </div>
    <d:legend chart="${chart}"/>
</div>
