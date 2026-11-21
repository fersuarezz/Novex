<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="axis" required="false" type="giis.ips.controller.dashboard.Axis" %>
<%@ attribute name="index" required="true" type="java.lang.Integer" %>
<%@ attribute name="labelKey" required="true" %>
<%@ attribute name="optional" required="false" type="java.lang.Boolean" %>
<%@ attribute name="swatches" required="false" type="java.lang.Boolean" %>
<%@ attribute name="min" required="true" type="java.lang.Integer" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%-- Una dimensión por la que partir el club y las opciones que se marcan en ella. Al comparar hay una; al explorar,
     dos (filas y columnas). El color de cada opción elegida es el que tendrá en las tarjetas y las gráficas.
     Las opciones de cada dimensión viven en su propia lista; solo la activa se ve y se envía. Los periodos son
     filas de fechas que el script convierte en opciones al enviar --%>
<c:set var="dimension" value="${empty axis ? '' : axis.dimension().name()}"/>
<c:set var="picks" value="${empty axis ? null : axis.picks()}"/>
<c:set var="byName" value="${index == 1 ? 'by' : 'by2'}"/>
<c:set var="pickName" value="${index == 1 ? 'pick' : 'pick2'}"/>
<c:set var="hideSwatches" value="${swatches == false ? 'compare-option--plain' : ''}"/>

<section class="inspector__section" data-axis="${index}" data-pick-name="${pickName}">
    <header class="inspector__head">
        <h2 class="inspector__title"><spring:message code="${labelKey}"/></h2>
    </header>
    <input type="hidden" name="${byName}" value="${dimension}" data-by>
    <div class="tabs tabs--grid" role="group" aria-label="<spring:message code='${labelKey}'/>">
        <c:if test="${optional}">
            <button type="button" class="tab ${empty dimension ? 'tab-active' : ''}" data-axis-by=""
                    aria-pressed="${empty dimension ? 'true' : 'false'}">
                <spring:message code="dashboard.compare.by.none"/></button>
        </c:if>
        <c:forEach var="candidate" items="${compareDimensions}">
            <button type="button" class="tab ${dimension == candidate ? 'tab-active' : ''}" data-axis-by="${candidate}"
                    aria-pressed="${dimension == candidate ? 'true' : 'false'}">
                <spring:message code="dashboard.compare.by.${candidate}"/></button>
        </c:forEach>
    </div>

    <div class="inspector__panel" data-axis-panel data-max="${maxSeries}" data-min="${min}" ${empty dimension ? 'hidden' : ''}>
        <p class="inspector__hint"><spring:message code="dashboard.compare.pick" arguments="${min}"/></p>
        <div class="compare-picker">
            <ul class="compare-options" data-options="FACILITY" ${dimension == 'FACILITY' ? '' : 'hidden'}>
                <c:forEach var="facility" items="${facilities}">
                    <c:set var="i" value="${empty picks ? -1 : picks.indexOf(facility.id().toString())}"/>
                    <li>
                        <label class="compare-option ${hideSwatches}" data-type="${facility.type().name()}">
                            <input type="checkbox" name="${pickName}" value="${facility.id()}" ${i >= 0 and dimension == 'FACILITY' ? 'checked' : ''}
                                   ${dimension == 'FACILITY' ? '' : 'disabled'}>
                            <span class="compare-option__swatch" style="--tone: var(--chart-series-${i >= 0 ? i : 0})" aria-hidden="true"></span>
                            <span><c:out value="${facility.name()}"/></span>
                        </label>
                    </li>
                </c:forEach>
            </ul>
            <ul class="compare-options" data-options="TYPE" ${dimension == 'TYPE' ? '' : 'hidden'}>
                <c:forEach var="type" items="${facilityTypes}">
                    <c:set var="i" value="${empty picks ? -1 : picks.indexOf(type.name())}"/>
                    <li>
                        <label class="compare-option ${hideSwatches}">
                            <input type="checkbox" name="${pickName}" value="${type.name()}" ${i >= 0 and dimension == 'TYPE' ? 'checked' : ''}
                                   ${dimension == 'TYPE' ? '' : 'disabled'}>
                            <span class="compare-option__swatch" style="--tone: var(--chart-series-${i >= 0 ? i : 0})" aria-hidden="true"></span>
                            <span><spring:message code="facility.list.filter.${type.name()}" text="${type.name()}"/></span>
                        </label>
                    </li>
                </c:forEach>
            </ul>
            <ul class="compare-options" data-options="ACTIVITY" ${dimension == 'ACTIVITY' ? '' : 'hidden'}>
                <c:forEach var="activity" items="${activities}">
                    <c:set var="i" value="${empty picks ? -1 : picks.indexOf(activity.name())}"/>
                    <li>
                        <label class="compare-option ${hideSwatches}">
                            <input type="checkbox" name="${pickName}" value="${activity}" ${i >= 0 and dimension == 'ACTIVITY' ? 'checked' : ''}
                                   ${dimension == 'ACTIVITY' ? '' : 'disabled'}>
                            <span class="compare-option__swatch" style="--tone: var(--chart-series-${i >= 0 ? i : 0})" aria-hidden="true"></span>
                            <span><spring:message code="dashboard.activity.${activity}"/></span>
                        </label>
                    </li>
                </c:forEach>
            </ul>

            <div class="period-editor" data-options="PERIOD" ${dimension == 'PERIOD' ? '' : 'hidden'}>
                <ol class="period-rows" data-period-rows>
                    <c:if test="${dimension == 'PERIOD'}">
                        <c:forEach var="range" items="${axis.ranges()}" varStatus="s">
                            <li class="period-row ${hideSwatches}" data-period-row>
                                <span class="compare-option__swatch" style="--tone: var(--chart-series-${s.index})" aria-hidden="true"></span>
                                <input type="date" value="${range.from()}" data-range-from aria-label="<spring:message code='dashboard.range.from'/>">
                                <i class="fa-solid fa-arrow-right-long" aria-hidden="true"></i>
                                <input type="date" value="${range.to()}" data-range-to aria-label="<spring:message code='dashboard.range.to'/>">
                                <button type="button" class="period-row__remove" data-period-remove
                                        aria-label="<spring:message code='dashboard.period.remove'/>" title="<spring:message code='dashboard.period.remove'/>">
                                    <i class="fa-solid fa-xmark" aria-hidden="true"></i></button>
                            </li>
                        </c:forEach>
                    </c:if>
                </ol>
                <template data-period-template>
                    <li class="period-row ${hideSwatches}" data-period-row>
                        <span class="compare-option__swatch" aria-hidden="true"></span>
                        <input type="date" data-range-from aria-label="<spring:message code='dashboard.range.from'/>">
                        <i class="fa-solid fa-arrow-right-long" aria-hidden="true"></i>
                        <input type="date" data-range-to aria-label="<spring:message code='dashboard.range.to'/>">
                        <button type="button" class="period-row__remove" data-period-remove
                                aria-label="<spring:message code='dashboard.period.remove'/>" title="<spring:message code='dashboard.period.remove'/>">
                            <i class="fa-solid fa-xmark" aria-hidden="true"></i></button>
                    </li>
                </template>
                <label class="period-add">
                    <span class="visually-hidden"><spring:message code="dashboard.period.add"/></span>
                    <select data-period-preset-select>
                        <option value=""><spring:message code="dashboard.period.add"/>…</option>
                        <c:forEach var="preset" items="${['THIS_WEEK','LAST_WEEK','THIS_MONTH','LAST_MONTH','SAME_MONTH_LAST_YEAR','THIS_YEAR','LAST_YEAR']}">
                            <option value="${preset}"><spring:message code="dashboard.period.preset.${preset}"/></option>
                        </c:forEach>
                        <option value="BLANK"><spring:message code="dashboard.period.preset.BLANK"/></option>
                    </select>
                </label>
            </div>
            <p class="compare-panel__hint" role="status" data-hint
               data-min-text="<spring:message code='dashboard.compare.needMore' arguments='${min}'/>"
               data-full-text="<spring:message code='dashboard.compare.full' arguments='${maxSeries}'/>"></p>
        </div>
    </div>
</section>
