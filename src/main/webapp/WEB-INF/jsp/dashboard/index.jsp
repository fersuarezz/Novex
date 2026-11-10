<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="d" tagdir="/WEB-INF/tags/dashboard" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>

<%-- Vista genérica: recorre los KPIs que devuelva el servicio, así que un KPI nuevo aparece sin tocarla --%>
<c:set var="filter" value="${dashboard.filter()}"/>

<t:layout titleKey="dashboard.title" wide="true">
    <div class="page-header">
        <h1><spring:message code="dashboard.title"/></h1>
    </div>
    <p class="page-header__subtitle">
        <spring:message code="dashboard.current.${dashboard.period()}"/> ·
        <t:date-range start="${dashboard.range().from()}" end="${dashboard.range().to()}"/>
    </p>

    <div class="toolbar">
        <nav class="tabs" aria-label="<spring:message code='dashboard.period.label'/>">
            <c:forEach var="p" items="${periods}">
                <a class="tab ${dashboard.period() == p ? 'tab-active' : ''}"
                   ${dashboard.period() == p ? 'aria-current="page"' : ''}
                   href="<c:url value='/dashboard'>
                            <c:param name='period' value='${p}'/>
                            <c:if test='${not empty filter.facilityId()}'><c:param name='facilityId' value='${filter.facilityId()}'/></c:if>
                            <c:if test='${empty filter.facilityId() and not empty filter.facilityType()}'><c:param name='facilityType' value='${filter.facilityType()}'/></c:if>
                            <c:if test='${not empty filter.activity()}'><c:param name='activity' value='${filter.activity()}'/></c:if>
                         </c:url>">
                    <spring:message code="dashboard.period.${p}"/></a>
            </c:forEach>
        </nav>

        <form method="get" action="<c:url value='/dashboard'/>" class="filter" data-dashboard-filter>
            <input type="hidden" name="period" value="${dashboard.period()}">
            <label class="filter-field"><spring:message code="dashboard.filter.activity"/>
                <select name="activity" data-activity>
                    <option value=""><spring:message code="dashboard.filter.allActivities"/></option>
                    <c:forEach var="activity" items="${activities}">
                        <option value="${activity}" ${filter.activity() == activity ? 'selected' : ''}>
                            <spring:message code="dashboard.activity.${activity}"/>
                        </option>
                    </c:forEach>
                </select>
            </label>
            <label class="filter-field"><spring:message code="dashboard.filter.facilityType"/>
                <select name="facilityType" data-facility-type>
                    <option value=""><spring:message code="dashboard.filter.allTypes"/></option>
                    <c:forEach var="type" items="${facilityTypes}">
                        <option value="${type.name()}" ${filter.facilityType() == type.name() ? 'selected' : ''}>
                            <spring:message code="facility.list.filter.${type.name()}" text="${type.name()}"/>
                        </option>
                    </c:forEach>
                </select>
            </label>
            <div class="filter-field">
                <%-- «Quitar filtros» va en la línea de la etiqueta, que ya ocupa su sitio: al aparecer no mueve los filtros --%>
                <div class="filter-field__header">
                    <label for="dashboard-facility"><spring:message code="dashboard.filter.facility"/></label>
                    <c:if test="${not filter.isEmpty()}">
                        <a class="filter-field__action" href="<c:url value='/dashboard'><c:param name='period' value='${dashboard.period()}'/></c:url>">
                            <spring:message code="dashboard.filter.clear"/>
                        </a>
                    </c:if>
                </div>
                <select id="dashboard-facility" name="facilityId" data-facility>
                    <option value=""><spring:message code="dashboard.filter.allFacilities"/></option>
                    <c:forEach var="facility" items="${facilities}">
                        <option value="${facility.id()}" data-type="${facility.type().name()}"
                                ${filter.facilityId() == facility.id() ? 'selected' : ''}><c:out value="${facility.name()}"/></option>
                    </c:forEach>
                </select>
            </div>
            <noscript>
                <button type="submit" class="btn btn-primary"><spring:message code="dashboard.filter.apply"/></button>
            </noscript>
        </form>
    </div>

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

    <script src="<c:url value='/resources/scripts/dashboard/filters.js'/>"></script>
</t:layout>
