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
<c:set var="periodAxis" value="${comparing and (rows.dimension() == 'PERIOD' or (not empty cols and cols.dimension() == 'PERIOD'))}"/>

<t:layout titleKey="dashboard.title" wide="true">
    <div class="page-header">
        <h1><spring:message code="dashboard.title"/></h1>
        <div class="tabs" role="group" aria-label="<spring:message code='dashboard.mode.label'/>">
            <button type="button" data-mode-switch="filter" class="tab ${mode == 'filter' ? 'tab-active' : ''}"
                    aria-pressed="${mode == 'filter' ? 'true' : 'false'}">
                <i class="fa-solid fa-chart-pie" aria-hidden="true"></i> <spring:message code="dashboard.mode.filter"/></button>
            <button type="button" data-mode-switch="compare" class="tab ${mode == 'compare' ? 'tab-active' : ''}"
                    aria-pressed="${mode == 'compare' ? 'true' : 'false'}">
                <i class="fa-solid fa-code-compare" aria-hidden="true"></i> <spring:message code="dashboard.mode.compare"/></button>
            <button type="button" data-mode-switch="explore" class="tab ${mode == 'explore' ? 'tab-active' : ''}"
                    aria-pressed="${mode == 'explore' ? 'true' : 'false'}">
                <i class="fa-solid fa-cubes" aria-hidden="true"></i> <spring:message code="dashboard.mode.explore"/></button>
        </div>
    </div>
    <p class="page-header__subtitle">
        <c:choose>
            <c:when test="${periodAxis}">
                <%-- Cada elemento trae sus fechas: aquí va lo que tienen en común, el límite que se haya puesto --%>
                <d:scope-label filter="${filter}"/>
            </c:when>
            <c:otherwise>
                <c:if test="${not empty activePeriod}"><spring:message code="dashboard.current.${activePeriod}"/> · </c:if>
                <t:date-range start="${shownRange.from()}" end="${shownRange.to()}"/>
            </c:otherwise>
        </c:choose>
        <c:if test="${mode == 'compare' and not empty comparison}">
            · <spring:message code="${periodAxis ? 'dashboard.compare.summaryPeriods' : 'dashboard.compare.summary'}" arguments="${comparison.series().size()}"/>
        </c:if>
        <c:if test="${exploring and not empty comparison}">
            · <spring:message code="dashboard.explore.summary" arguments="${comparison.series().size()}"/>
        </c:if>
    </p>

    <div class="dashboard-workspace">
        <%-- Un solo formulario: periodo, fechas, modo, límites y elementos viajan juntos en la URL, así que cualquier
             vista se puede compartir con el enlace. Es el panel de la izquierda; a la derecha, lo que sale de él --%>
        <form method="get" action="<c:url value='/dashboard'/>" class="card inspector" data-dashboard-form
              data-today="${today}">
            <input type="hidden" name="mode" value="${mode}" data-mode>
            <%-- Con rango propio no hay periodo: si viajara también, mandaría sobre las fechas --%>
            <input type="hidden" name="period" value="${query.periodOrDefault()}" data-period ${empty customRange ? '' : 'disabled'}>

            <%-- Si lo que se compara son periodos, cada elemento trae los suyos y este no pinta nada --%>
            <section class="inspector__section" data-global-period ${periodAxis ? 'hidden' : ''}>
                <header class="inspector__head">
                    <h2 class="inspector__title"><spring:message code="dashboard.period.label"/></h2>
                </header>
                <div class="tabs tabs--grid" role="group" aria-label="<spring:message code='dashboard.period.label'/>">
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
                <c:if test="${invalidRange}">
                    <p class="alert error" role="alert"><spring:message code="dashboard.range.invalid"/></p>
                </c:if>
            </section>

            <c:choose>
                <c:when test="${comparing}">
                    <%-- Comparar es partir el club por algo y marcar qué opciones se ponen frente a frente. Explorar cruza dos
                         de esas dimensiones: filas y columnas --%>
                    <d:axis-picker axis="${rows}" index="1" labelKey="${exploring ? 'dashboard.explore.rows' : 'dashboard.compare.by'}"
                                   min="${exploring ? 1 : minSeries}" swatches="${not exploring or empty cols}"/>
                    <c:if test="${exploring}">
                        <d:axis-picker axis="${cols}" index="2" labelKey="dashboard.explore.cols" optional="true" min="1"/>
                    </c:if>

                    <%-- Lo mismo que los filtros del resumen, pero ahora limitan a todos los elementos a la vez: partir por
                         tipo y limitar a bonos son los tipos de bono; partir por tipo y limitar a cursillos, los de cursillo.
                         Solo se ofrece lo que ninguna dimensión decide ya --%>
                    <section class="inspector__section" data-scope-row>
                        <header class="inspector__head">
                            <h2 class="inspector__title"><spring:message code="dashboard.compare.scope"/></h2>
                        </header>
                        <div class="inspector__fields">
                            <label class="filter-field" data-scope="activity">
                                <span class="visually-hidden"><spring:message code="dashboard.filter.activity"/></span>
                                <select name="activity" data-scope-select>
                                    <option value=""><spring:message code="dashboard.compare.anyActivity"/></option>
                                    <c:forEach var="activity" items="${activities}">
                                        <option value="${activity}" ${filter.activity() == activity ? 'selected' : ''}>
                                            <spring:message code="dashboard.activity.${activity}"/>
                                        </option>
                                    </c:forEach>
                                </select>
                            </label>
                            <label class="filter-field" data-scope="type">
                                <span class="visually-hidden"><spring:message code="dashboard.filter.facilityType"/></span>
                                <select name="facilityType" data-scope-select data-scope-type>
                                    <option value=""><spring:message code="dashboard.compare.anyType"/></option>
                                    <c:forEach var="type" items="${facilityTypes}">
                                        <option value="${type.name()}" ${filter.facilityType() == type.name() ? 'selected' : ''}>
                                            <spring:message code="facility.list.filter.${type.name()}" text="${type.name()}"/>
                                        </option>
                                    </c:forEach>
                                </select>
                            </label>
                            <label class="filter-field" data-scope="facility">
                                <span class="visually-hidden"><spring:message code="dashboard.filter.facility"/></span>
                                <select name="facilityId" data-scope-select data-scope-facility>
                                    <option value=""><spring:message code="dashboard.filter.allFacilities"/></option>
                                    <c:forEach var="facility" items="${facilities}">
                                        <option value="${facility.id()}" data-type="${facility.type().name()}"
                                                ${filter.facilityId() == facility.id() ? 'selected' : ''}><c:out value="${facility.name()}"/></option>
                                    </c:forEach>
                                </select>
                            </label>
                        </div>
                        <p class="inspector__hint"><spring:message code="dashboard.compare.scope.hint"/>.</p>
                    </section>
                </c:when>
                <c:otherwise>
                    <section class="inspector__section">
                        <header class="inspector__head">
                            <h2 class="inspector__title"><spring:message code="dashboard.filter.title"/></h2>
                            <c:if test="${not filter.isEmpty()}">
                                <a class="inspector__link" href="<c:url value='/dashboard'>
                                        <c:if test='${not empty activePeriod}'><c:param name='period' value='${activePeriod}'/></c:if>
                                        <c:if test='${not empty customRange}'><c:param name='from' value='${customRange.from()}'/><c:param name='to' value='${customRange.to()}'/></c:if>
                                    </c:url>">
                                    <spring:message code="dashboard.filter.clear"/>
                                </a>
                            </c:if>
                        </header>
                        <div class="inspector__fields">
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
                        </div>
                    </section>
                </c:otherwise>
            </c:choose>
            <noscript>
                <button type="submit" class="btn btn-primary"><spring:message code="dashboard.filter.apply"/></button>
            </noscript>
        </form>

        <div class="dashboard-results">
        <c:choose>
            <c:when test="${exploring and empty cubeJson}">
                <p class="kpi-card__empty compare-empty" role="status">
                    <i class="fa-solid fa-cubes" aria-hidden="true"></i>
                    <spring:message code="dashboard.explore.empty"/>
                </p>
            </c:when>
            <c:when test="${exploring}">
                <d:explorer cubeJson="${cubeJson}"/>
            </c:when>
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
        </div>
    </div>

    <script src="<c:url value='/resources/scripts/dashboard/filters.js'/>"></script>
    <c:if test="${exploring and not empty cubeJson}">
        <script src="<c:url value='/resources/scripts/dashboard/explorer.js'/>"></script>
    </c:if>
</t:layout>
