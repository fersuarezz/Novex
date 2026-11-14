<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="d" tagdir="/WEB-INF/tags/dashboard" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>

<%-- Vista genérica: recorre los KPIs que devuelva el servicio, así que un KPI nuevo aparece sin tocarla.
     Dos modos: «Resumen» (un filtro) y «Comparar» (el club partido por instalaciones, tipos o actividad) --%>
<c:set var="activePeriod" value="${empty customRange ? query.periodOrDefault() : null}"/>
<c:set var="shownRange" value="${comparing ? range : dashboard.range()}"/>
<c:set var="filter" value="${comparing ? query.filter() : dashboard.filter()}"/>

<t:layout titleKey="dashboard.title" wide="true">
    <div class="page-header">
        <h1><spring:message code="dashboard.title"/></h1>
        <div class="tabs" role="group" aria-label="<spring:message code='dashboard.mode.label'/>">
            <button type="button" data-mode-switch="filter" class="tab ${comparing ? '' : 'tab-active'}"
                    aria-pressed="${comparing ? 'false' : 'true'}">
                <i class="fa-solid fa-chart-pie" aria-hidden="true"></i> <spring:message code="dashboard.mode.filter"/></button>
            <button type="button" data-mode-switch="compare" class="tab ${comparing ? 'tab-active' : ''}"
                    aria-pressed="${comparing ? 'true' : 'false'}">
                <i class="fa-solid fa-code-compare" aria-hidden="true"></i> <spring:message code="dashboard.mode.compare"/></button>
        </div>
    </div>
    <p class="page-header__subtitle">
        <c:if test="${not empty activePeriod}"><spring:message code="dashboard.current.${activePeriod}"/> · </c:if>
        <t:date-range start="${shownRange.from()}" end="${shownRange.to()}"/>
        <c:if test="${comparing and not empty comparison}">
            · <spring:message code="dashboard.compare.summary" arguments="${comparison.series().size()}"/>
        </c:if>
    </p>

    <%-- Un solo formulario: periodo, fechas, modo, límites y elementos viajan juntos en la URL, así que cualquier
         vista se puede compartir con el enlace --%>
    <form method="get" action="<c:url value='/dashboard'/>" class="card dashboard-controls" data-dashboard-form>
        <input type="hidden" name="mode" value="${comparing ? 'compare' : 'filter'}" data-mode>
        <%-- Con rango propio no hay periodo: si viajara también, mandaría sobre las fechas --%>
        <input type="hidden" name="period" value="${query.periodOrDefault()}" data-period ${empty customRange ? '' : 'disabled'}>

        <div class="dashboard-controls__row">
            <span class="dashboard-controls__label"><spring:message code="dashboard.period.label"/></span>
            <div class="tabs" role="group" aria-label="<spring:message code='dashboard.period.label'/>">
                <c:forEach var="p" items="${periods}">
                    <button type="button" class="tab ${activePeriod == p ? 'tab-active' : ''}"
                            aria-pressed="${activePeriod == p ? 'true' : 'false'}" data-period-preset="${p}">
                        <spring:message code="dashboard.period.${p}"/></button>
                </c:forEach>
                <button type="button" class="tab ${empty customRange ? '' : 'tab-active'}"
                        aria-pressed="${empty customRange ? 'false' : 'true'}" data-period-custom>
                    <spring:message code="dashboard.range.custom"/></button>
            </div>
            <%-- Las fechas solo aparecen al elegir «Personalizado» --%>
            <div class="date-range-fields" data-range-fields ${empty customRange ? 'hidden' : ''}>
                <input type="date" name="from" value="${customRange.from()}" data-range-from
                       aria-label="<spring:message code='dashboard.range.from'/>">
                <i class="fa-solid fa-arrow-right-long" aria-hidden="true"></i>
                <input type="date" name="to" value="${customRange.to()}" data-range-to
                       aria-label="<spring:message code='dashboard.range.to'/>">
            </div>
        </div>
        <c:if test="${invalidRange}">
            <p class="alert error" role="alert"><spring:message code="dashboard.range.invalid"/></p>
        </c:if>

        <c:choose>
            <c:when test="${comparing}">
                <%-- Comparar es partir el club por algo y marcar qué opciones se ponen frente a frente --%>
                <div class="dashboard-controls__row">
                    <span class="dashboard-controls__label"><spring:message code="dashboard.compare.by"/></span>
                    <input type="hidden" name="by" value="${compareBy}" data-by>
                    <div class="tabs" role="group" aria-label="<spring:message code='dashboard.compare.by'/>">
                        <c:forEach var="dimension" items="${compareDimensions}">
                            <button type="button" class="tab ${compareBy == dimension ? 'tab-active' : ''}"
                                    aria-pressed="${compareBy == dimension ? 'true' : 'false'}" data-compare-by="${dimension}">
                                <spring:message code="dashboard.compare.by.${dimension}"/></button>
                        </c:forEach>
                    </div>
                </div>

                <div class="dashboard-controls__row dashboard-controls__row--top" data-compare-panel data-max="${maxSeries}" data-min="${minSeries}">
                    <span class="dashboard-controls__label"><spring:message code="dashboard.compare.pick" arguments="${minSeries}"/></span>
                    <div class="compare-picker">
                        <%-- Una lista por dimensión; solo la activa se ve y se envía. El color de cada elegida es el que
                             tendrá en las tarjetas y las gráficas --%>
                        <ul class="compare-options" data-options="FACILITY" ${compareBy == 'FACILITY' ? '' : 'hidden'}>
                            <c:forEach var="facility" items="${facilities}">
                                <c:set var="i" value="${picked.indexOf(facility.id().toString())}"/>
                                <li>
                                    <label class="compare-option" data-type="${facility.type().name()}">
                                        <input type="checkbox" name="pick" value="${facility.id()}" ${i >= 0 and compareBy == 'FACILITY' ? 'checked' : ''}
                                               ${compareBy == 'FACILITY' ? '' : 'disabled'}>
                                        <span class="compare-option__swatch" style="--tone: var(--chart-series-${i >= 0 ? i : 0})" aria-hidden="true"></span>
                                        <span><c:out value="${facility.name()}"/></span>
                                    </label>
                                </li>
                            </c:forEach>
                        </ul>
                        <ul class="compare-options" data-options="TYPE" ${compareBy == 'TYPE' ? '' : 'hidden'}>
                            <c:forEach var="type" items="${facilityTypes}">
                                <c:set var="i" value="${picked.indexOf(type.name())}"/>
                                <li>
                                    <label class="compare-option">
                                        <input type="checkbox" name="pick" value="${type.name()}" ${i >= 0 and compareBy == 'TYPE' ? 'checked' : ''}
                                               ${compareBy == 'TYPE' ? '' : 'disabled'}>
                                        <span class="compare-option__swatch" style="--tone: var(--chart-series-${i >= 0 ? i : 0})" aria-hidden="true"></span>
                                        <span><spring:message code="facility.list.filter.${type.name()}" text="${type.name()}"/></span>
                                    </label>
                                </li>
                            </c:forEach>
                        </ul>
                        <ul class="compare-options" data-options="ACTIVITY" ${compareBy == 'ACTIVITY' ? '' : 'hidden'}>
                            <c:forEach var="activity" items="${activities}">
                                <c:set var="i" value="${picked.indexOf(activity.name())}"/>
                                <li>
                                    <label class="compare-option">
                                        <input type="checkbox" name="pick" value="${activity}" ${i >= 0 and compareBy == 'ACTIVITY' ? 'checked' : ''}
                                               ${compareBy == 'ACTIVITY' ? '' : 'disabled'}>
                                        <span class="compare-option__swatch" style="--tone: var(--chart-series-${i >= 0 ? i : 0})" aria-hidden="true"></span>
                                        <span><spring:message code="dashboard.activity.${activity}"/></span>
                                    </label>
                                </li>
                            </c:forEach>
                        </ul>
                        <p class="compare-panel__hint" role="status" data-hint
                           data-min-text="<spring:message code='dashboard.compare.needMore' arguments='${minSeries}'/>"
                           data-full-text="<spring:message code='dashboard.compare.full' arguments='${maxSeries}'/>"></p>
                    </div>
                </div>

                <%-- Lo mismo que los filtros del resumen, pero ahora limitan a todos los elementos a la vez: partir por
                     tipo y limitar a bonos son los tipos de bono; partir por tipo y limitar a cursillos, los de cursillo --%>
                <div class="dashboard-controls__row">
                    <span class="dashboard-controls__label"><spring:message code="dashboard.compare.scope"/></span>
                    <div class="filter">
                        <label class="filter-field" data-scope="activity" ${compareBy == 'ACTIVITY' ? 'hidden' : ''}>
                            <span class="visually-hidden"><spring:message code="dashboard.filter.activity"/></span>
                            <select name="activity" data-scope-select ${compareBy == 'ACTIVITY' ? 'disabled' : ''}>
                                <option value=""><spring:message code="dashboard.compare.anyActivity"/></option>
                                <c:forEach var="activity" items="${activities}">
                                    <option value="${activity}" ${filter.activity() == activity ? 'selected' : ''}>
                                        <spring:message code="dashboard.activity.${activity}"/>
                                    </option>
                                </c:forEach>
                            </select>
                        </label>
                        <label class="filter-field" data-scope="type" ${compareBy == 'TYPE' ? 'hidden' : ''}>
                            <span class="visually-hidden"><spring:message code="dashboard.filter.facilityType"/></span>
                            <select name="facilityType" data-scope-select data-scope-type ${compareBy == 'TYPE' ? 'disabled' : ''}>
                                <option value=""><spring:message code="dashboard.compare.anyType"/></option>
                                <c:forEach var="type" items="${facilityTypes}">
                                    <option value="${type.name()}" ${filter.facilityType() == type.name() ? 'selected' : ''}>
                                        <spring:message code="facility.list.filter.${type.name()}" text="${type.name()}"/>
                                    </option>
                                </c:forEach>
                            </select>
                        </label>
                    </div>
                </div>
            </c:when>
            <c:otherwise>
                <div class="dashboard-controls__row">
                    <span class="dashboard-controls__label"><spring:message code="dashboard.filter.title"/></span>
                    <div class="filter">
                        <label class="filter-field"><span class="visually-hidden"><spring:message code="dashboard.filter.activity"/></span>
                            <select name="activity" data-activity>
                                <option value=""><spring:message code="dashboard.filter.allActivities"/></option>
                                <c:forEach var="activity" items="${activities}">
                                    <option value="${activity}" ${filter.activity() == activity ? 'selected' : ''}>
                                        <spring:message code="dashboard.activity.${activity}"/>
                                    </option>
                                </c:forEach>
                            </select>
                        </label>
                        <label class="filter-field"><span class="visually-hidden"><spring:message code="dashboard.filter.facilityType"/></span>
                            <select name="facilityType" data-facility-type>
                                <option value=""><spring:message code="dashboard.filter.allTypes"/></option>
                                <c:forEach var="type" items="${facilityTypes}">
                                    <option value="${type.name()}" ${filter.facilityType() == type.name() ? 'selected' : ''}>
                                        <spring:message code="facility.list.filter.${type.name()}" text="${type.name()}"/>
                                    </option>
                                </c:forEach>
                            </select>
                        </label>
                        <label class="filter-field"><span class="visually-hidden"><spring:message code="dashboard.filter.facility"/></span>
                            <select id="dashboard-facility" name="facilityId" data-facility>
                                <option value=""><spring:message code="dashboard.filter.allFacilities"/></option>
                                <c:forEach var="facility" items="${facilities}">
                                    <option value="${facility.id()}" data-type="${facility.type().name()}"
                                            ${filter.facilityId() == facility.id() ? 'selected' : ''}><c:out value="${facility.name()}"/></option>
                                </c:forEach>
                            </select>
                        </label>
                        <c:if test="${not filter.isEmpty()}">
                            <a class="btn dashboard-controls__clear" href="<c:url value='/dashboard'>
                                    <c:if test='${not empty activePeriod}'><c:param name='period' value='${activePeriod}'/></c:if>
                                    <c:if test='${not empty customRange}'><c:param name='from' value='${customRange.from()}'/><c:param name='to' value='${customRange.to()}'/></c:if>
                                </c:url>">
                                <spring:message code="dashboard.filter.clear"/>
                            </a>
                        </c:if>
                    </div>
                </div>
            </c:otherwise>
        </c:choose>
        <noscript>
            <button type="submit" class="btn btn-primary"><spring:message code="dashboard.filter.apply"/></button>
        </noscript>
    </form>

    <c:choose>
        <c:when test="${comparing and empty comparison}">
            <p class="kpi-card__empty compare-empty" role="status">
                <i class="fa-solid fa-code-compare" aria-hidden="true"></i>
                <spring:message code="dashboard.compare.needMore" arguments="${minSeries}"/>
            </p>
        </c:when>
        <c:when test="${comparing}">
            <section class="dashboard-section" aria-labelledby="dashboard-kpis">
                <h2 class="dashboard-section__title" id="dashboard-kpis"><spring:message code="dashboard.section.kpis"/></h2>
                <div class="dashboard-grid dashboard-grid--compare">
                    <c:forEach var="key" items="${comparison.kpiKeys()}">
                        <d:compare-tile comparison="${comparison}" key="${key}"/>
                    </c:forEach>
                </div>
            </section>

            <c:if test="${not empty comparison.kpiKeysWithChart()}">
                <section class="dashboard-section" aria-labelledby="dashboard-charts">
                    <h2 class="dashboard-section__title" id="dashboard-charts"><spring:message code="dashboard.section.charts"/></h2>
                    <div class="dashboard-grid dashboard-grid--charts">
                        <c:forEach var="key" items="${comparison.kpiKeysWithChart()}">
                            <d:compare-chart comparison="${comparison}" key="${key}"/>
                        </c:forEach>
                    </div>
                </section>
            </c:if>
        </c:when>
        <c:otherwise>
            <section class="dashboard-section" aria-labelledby="dashboard-kpis">
                <h2 class="dashboard-section__title" id="dashboard-kpis"><spring:message code="dashboard.section.kpis"/></h2>
                <div class="dashboard-grid dashboard-grid--kpis">
                    <c:forEach var="kpi" items="${dashboard.kpis()}">
                        <d:kpi-tile kpi="${kpi}"/>
                    </c:forEach>
                </div>
            </section>

            <c:if test="${not empty dashboard.kpisWithChart()}">
                <section class="dashboard-section" aria-labelledby="dashboard-charts">
                    <h2 class="dashboard-section__title" id="dashboard-charts"><spring:message code="dashboard.section.charts"/></h2>
                    <div class="dashboard-grid dashboard-grid--charts">
                        <c:forEach var="kpi" items="${dashboard.kpisWithChart()}">
                            <d:chart-card kpi="${kpi}"/>
                        </c:forEach>
                    </div>
                </section>
            </c:if>
        </c:otherwise>
    </c:choose>

    <script src="<c:url value='/resources/scripts/dashboard/filters.js'/>"></script>
</t:layout>
