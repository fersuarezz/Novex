<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" import="java.time.format.DateTimeFormatter" %>
<%@ attribute name="chart" required="true" type="giis.ips.domain.model.dashboard.ChartDto" %>
<%@ attribute name="label" required="true" %>
<%@ attribute name="scale" required="false" type="java.math.BigDecimal" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="d" tagdir="/WEB-INF/tags/dashboard" %>
<%-- Columnas apiladas en el tiempo: una por día o por mes, con la primera serie abajo. Al pasar el ratón cada
     columna muestra su desglose; los lectores de pantalla leen la tabla oculta y la leyenda enlaza a cada vista --%>
<c:set var="count" value="${chart.columns().size()}"/>
<c:set var="top" value="${empty scale ? chart.maxColumnTotal() : scale}"/>
<c:set var="pattern" value="${chart.bucket() == 'MONTH' ? 'MMM' : (count <= 7 ? 'EEE d' : 'd')}"/>
<c:set var="formatter" value="${DateTimeFormatter.ofPattern(pattern, pageContext.response.locale)}"/>
<div class="kpi-columns">
    <div class="kpi-columns__plot" aria-hidden="true">
        <span class="kpi-columns__max"><d:value value="${top}" unit="${chart.unit()}"/></span>
        <ol class="kpi-columns__bars" style="--columns: ${count}">
            <c:forEach var="column" items="${chart.columns()}" varStatus="s">
                <%-- Con muchos días solo se rotula uno por semana (1, 8, 15...) para que no se pisen --%>
                <c:set var="labelled" value="${count <= 12 or (column.range().from().dayOfMonth - 1) % 7 == 0}"/>
                <%-- Si la tarjeta es estrecha, los meses se rotulan uno sí y otro no, contando desde el actual --%>
                <c:set var="minor" value="${chart.bucket() == 'MONTH' and (count - 1 - s.index) % 2 == 1}"/>
                <c:set var="edge" value="${s.index < count / 4 ? ' kpi-columns__column--start' : (s.index >= count * 3 / 4 ? ' kpi-columns__column--end' : '')}"/>
                <li class="kpi-columns__column${edge}">
                    <span class="kpi-columns__area">
                        <span class="kpi-columns__stack" style="height: ${chart.percentOfColumnOn(column, scale)}%">
                            <c:forEach var="value" items="${column.values()}" varStatus="v">
                                <c:if test="${value.signum() > 0}">
                                    <c:set var="tone" value="${chart.points()[v.index].tone()}"/>
                                    <span class="kpi-columns__segment"
                                          style="flex-grow: ${value}; --tone: var(--chart-${empty tone ? ('series-' += (v.index % 6)) : tone})"></span>
                                </c:if>
                            </c:forEach>
                        </span>
                    </span>
                    <span class="kpi-columns__label${minor ? ' kpi-columns__label--minor' : ''}">${labelled ? formatter.format(column.range().from()) : ''}</span>
                    <span class="kpi-columns__tip">
                        <strong><t:date-range start="${column.range().from()}" end="${column.range().to()}"/></strong>
                        <c:forEach var="value" items="${column.values()}" varStatus="v">
                            <c:set var="point" value="${chart.points()[v.index]}"/>
                            <span class="kpi-columns__tip-row">
                                <span class="kpi-legend__swatch" style="--tone: var(--chart-${empty point.tone() ? ('series-' += (v.index % 6)) : point.tone()})"></span>
                                <span><d:label point="${point}"/></span>
                                <span class="kpi-columns__tip-value"><d:value value="${value}" unit="${chart.unit()}"/></span>
                            </span>
                        </c:forEach>
                    </span>
                </li>
            </c:forEach>
        </ol>
    </div>

    <d:legend chart="${chart}"/>

    <%-- Se oculta el contenedor y no la tabla: a una tabla no se le aplican height ni overflow, así que seguiría
         ocupando todas sus filas y alargaría la página por debajo del menú lateral --%>
    <div class="visually-hidden">
    <table>
        <caption>${label}</caption>
        <thead>
            <tr>
                <th scope="col"><spring:message code="dashboard.chart.date"/></th>
                <c:forEach var="point" items="${chart.points()}">
                    <th scope="col"><d:label point="${point}"/></th>
                </c:forEach>
            </tr>
        </thead>
        <tbody>
            <c:forEach var="column" items="${chart.columns()}">
                <tr>
                    <th scope="row"><t:date-range start="${column.range().from()}" end="${column.range().to()}"/></th>
                    <c:forEach var="value" items="${column.values()}">
                        <td><d:value value="${value}" unit="${chart.unit()}"/></td>
                    </c:forEach>
                </tr>
            </c:forEach>
        </tbody>
    </table>
    </div>
</div>
