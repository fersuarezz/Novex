<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="cubeJson" required="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%-- Esqueleto de la vista «Explorar». Las cifras llegan en el JSON de abajo (todas las de todas las celdas) y el
     script las dibuja: cambiar de cifra, de gráfica o de orden no vuelve al servidor. Cada selector se rellena
     al arrancar; los textos que el script necesita viajan en los atributos data-t-* --%>
<section class="card explorer" data-explorer aria-label="<spring:message code='dashboard.explore.chart'/>"
         data-t-no-data="<spring:message code='dashboard.explore.noData'/>"
         data-t-day="<spring:message code='dashboard.explore.day' arguments='{n}'/>"
         data-t-month="<spring:message code='dashboard.explore.month' arguments='{n}'/>"
         data-t-element="<spring:message code='dashboard.explore.element'/>"
         data-t-needs-columns="<spring:message code='dashboard.explore.needsColumns'/>"
         data-t-not-stackable="<spring:message code='dashboard.explore.notStackable'/>"
         data-t-no-evolution="<spring:message code='dashboard.explore.noEvolution'/>"
         data-t-size-none="<spring:message code='dashboard.explore.sizeNone'/>"
         data-t-total="<spring:message code='dashboard.explore.total'/>">
    <script type="application/json" data-cube>${cubeJson}</script>

    <div class="explorer__bar">
        <label class="explorer__field">
            <span class="visually-hidden"><spring:message code="dashboard.explore.measure"/></span>
            <select data-ex="measure"></select>
        </label>
        <div class="tabs" role="group" aria-label="<spring:message code='dashboard.explore.chart'/>">
            <button type="button" class="tab" data-ex-chart="BARS"><i class="fa-solid fa-chart-bar" aria-hidden="true"></i>
                <spring:message code="dashboard.explore.chart.BARS"/></button>
            <button type="button" class="tab" data-ex-chart="STACKED"><i class="fa-solid fa-bars-staggered" aria-hidden="true"></i>
                <spring:message code="dashboard.explore.chart.STACKED"/></button>
            <button type="button" class="tab" data-ex-chart="HEATMAP"><i class="fa-solid fa-table-cells" aria-hidden="true"></i>
                <spring:message code="dashboard.explore.chart.HEATMAP"/></button>
            <button type="button" class="tab" data-ex-chart="SCATTER"><i class="fa-solid fa-braille" aria-hidden="true"></i>
                <spring:message code="dashboard.explore.chart.SCATTER"/></button>
            <button type="button" class="tab" data-ex-chart="EVOLUTION"><i class="fa-solid fa-chart-line" aria-hidden="true"></i>
                <spring:message code="dashboard.explore.chart.EVOLUTION"/></button>
            <button type="button" class="tab" data-ex-chart="TABLE"><i class="fa-solid fa-table" aria-hidden="true"></i>
                <spring:message code="dashboard.explore.chart.TABLE"/></button>
        </div>
    </div>

    <div class="explorer__bar explorer__bar--options">
        <label class="explorer__field" data-ex-opt="sort">
            <span class="explorer__label"><spring:message code="dashboard.explore.sort"/></span>
            <select data-ex="sort">
                <option value="natural"><spring:message code="dashboard.explore.sort.natural"/></option>
                <option value="desc"><spring:message code="dashboard.explore.sort.desc"/></option>
                <option value="asc"><spring:message code="dashboard.explore.sort.asc"/></option>
                <option value="name"><spring:message code="dashboard.explore.sort.name"/></option>
            </select>
        </label>
        <label class="explorer__field" data-ex-opt="y">
            <span class="explorer__label"><spring:message code="dashboard.explore.axisY"/></span>
            <select data-ex="y"></select>
        </label>
        <label class="explorer__field" data-ex-opt="size">
            <span class="explorer__label"><spring:message code="dashboard.explore.size"/></span>
            <select data-ex="size"></select>
        </label>
        <label class="explorer__check" data-ex-opt="scale">
            <input type="checkbox" data-ex="scale" checked>
            <spring:message code="dashboard.explore.sameScale"/>
        </label>
        <span class="explorer__spacer"></span>
        <button type="button" class="icon-button" data-ex-swap data-ex-opt="swap"
                title="<spring:message code='dashboard.explore.swap'/>" aria-label="<spring:message code='dashboard.explore.swap'/>">
            <i class="fa-solid fa-right-left" aria-hidden="true"></i></button>
        <button type="button" class="icon-button" data-ex-csv
                title="<spring:message code='dashboard.explore.download'/>" aria-label="<spring:message code='dashboard.explore.download'/>">
            <i class="fa-solid fa-download" aria-hidden="true"></i></button>
    </div>

    <p class="explorer__note" role="status" data-ex-note hidden></p>
    <div class="explorer__stage" data-ex-stage></div>
    <div class="explorer__legend" data-ex-legend></div>
    <div class="explorer__tooltip" role="tooltip" data-ex-tooltip hidden></div>
</section>
