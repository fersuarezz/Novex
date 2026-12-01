<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" import="java.time.format.DateTimeFormatter" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="a" tagdir="/WEB-INF/tags/audit" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<t:layout titleKey="audit.summary.title" wide="${true}">
    <c:set var="locale" value="${pageContext.response.locale}"/>
    <c:set var="eco" value="${summary.economic()}"/>
    <c:set var="inc" value="${summary.incidents()}"/>
    <c:set var="rep" value="${summary.repairs()}"/>

    <div class="page-header">
        <h1><spring:message code="audit.summary.title"/></h1>
        <a:tabs active="summary"/>
    </div>
    <p class="page-header__subtitle">
        <spring:message code="audit.summary.subtitle"/>
        <strong><t:date-range start="${range.from()}" end="${range.to()}"/></strong>
    </p>

    <c:if test="${invalidRange}">
        <spring:message code="audit.filter.invalidRange" var="txtInvalidRange"/>
        <t:alert tipo="error" mensaje="${txtInvalidRange}"/>
    </c:if>
    <c:if test="${not empty exportErrorKey}">
        <spring:message code="${exportErrorKey}" var="txtExportError"/>
        <t:alert tipo="error" mensaje="${txtExportError}"/>
    </c:if>

    <form method="get" action="<c:url value='/audit/summary'/>" class="toolbar audit-range"
          aria-label="<spring:message code='audit.summary.range'/>">
        <label class="form-field">
            <spring:message code="audit.filter.from"/>
            <input type="date" name="from" value="${range.from()}" required/>
        </label>
        <label class="form-field">
            <spring:message code="audit.filter.to"/>
            <input type="date" name="to" value="${range.to()}" required/>
        </label>
        <button type="submit" class="btn"><spring:message code="audit.summary.apply"/></button>
        <button type="button" class="btn btn-primary audit-range__export" data-modal-open="export-modal">
            <i class="fa-solid fa-download" aria-hidden="true"></i>
            <spring:message code="audit.export.button"/>
        </button>
    </form>

    <%-- Pestañas: el script enseña un resumen cada vez. Sin script son enlaces a cada resumen y se ven todos --%>
    <nav class="audit-summary-nav" aria-label="<spring:message code='audit.summary.sections'/>" data-summary-tabs>
        <a href="#economic"><i class="fa-solid fa-euro-sign" aria-hidden="true"></i><spring:message code="audit.summary.economic"/></a>
        <a href="#incidents"><i class="fa-solid fa-triangle-exclamation" aria-hidden="true"></i><spring:message code="audit.summary.incidents"/></a>
        <a href="#usage"><i class="fa-solid fa-building" aria-hidden="true"></i><spring:message code="audit.summary.usage"/></a>
        <a href="#repairs"><i class="fa-solid fa-screwdriver-wrench" aria-hidden="true"></i><spring:message code="audit.summary.repairs"/></a>
    </nav>

    <%-- Actividad económica --%>
    <section class="card audit-section" id="economic" aria-labelledby="economic-title">
        <h2 class="audit-section__title" id="economic-title">
            <span class="kpi-icon kpi-icon--REVENUE" aria-hidden="true"><i class="fa-solid fa-euro-sign"></i></span><spring:message code="audit.summary.economic"/>
        </h2>
        <dl class="audit-stats">
            <a:stat labelKey="audit.summary.economic.total" hintKey="audit.summary.economic.total.hint">
                <t:money value="${eco.totalRevenue()}"/>
            </a:stat>
            <a:stat labelKey="audit.summary.economic.passes">
                <t:money value="${eco.passesRevenue()}"/>
            </a:stat>
            <a:stat labelKey="audit.summary.economic.passPurchases">${eco.passPurchases()}</a:stat>
            <a:stat labelKey="audit.summary.economic.passesSold">${eco.passesSold()}</a:stat>
            <a:stat labelKey="audit.summary.economic.collectedFees">
                <t:money value="${eco.collectedFees()}"/>
            </a:stat>
            <a:stat labelKey="audit.summary.economic.rentals" hintKey="audit.summary.economic.rentals.hint">
                <t:money value="${eco.rentalsRevenue()}"/>
            </a:stat>
        </dl>

        <div class="audit-columns">
            <section class="audit-table-block">
                <h3 class="audit-table-block__title"><spring:message code="audit.summary.economic.fees"/></h3>
                <div class="table-scroll">
                    <table class="data-table audit-summary-table">
                        <thead>
                            <tr>
                                <th scope="col"><spring:message code="audit.summary.economic.receiptStatus"/></th>
                                <th scope="col" class="col-number"><spring:message code="audit.summary.economic.receipts"/></th>
                                <th scope="col" class="col-number"><spring:message code="audit.summary.economic.amount"/></th>
                            </tr>
                        </thead>
                        <tbody>
                            <c:forEach var="fee" items="${eco.fees()}">
                                <tr>
                                    <th scope="row">
                                        <spring:message code="receipt.status.${fee.status()}"/>
                                        <small class="audit-muted"><spring:message code="audit.summary.economic.receiptStatus.${fee.status()}"/></small>
                                    </th>
                                    <td class="col-number">${fee.receipts()}</td>
                                    <td class="col-number"><t:money value="${fee.amount()}"/></td>
                                </tr>
                            </c:forEach>
                        </tbody>
                    </table>
                </div>
            </section>

            <section class="audit-table-block">
                <h3 class="audit-table-block__title"><spring:message code="audit.summary.economic.byMonth"/></h3>
                <div class="table-scroll">
                    <table class="data-table audit-summary-table">
                        <thead>
                            <tr>
                                <th scope="col"><spring:message code="audit.summary.economic.month"/></th>
                                <th scope="col" class="col-number"><spring:message code="audit.summary.economic.passes"/></th>
                                <th scope="col" class="col-number"><spring:message code="audit.summary.economic.collectedFees"/></th>
                                <th scope="col" class="col-number"><spring:message code="audit.summary.economic.rentals"/></th>
                                <th scope="col" class="col-number"><spring:message code="audit.summary.economic.monthTotal"/></th>
                            </tr>
                        </thead>
                        <tbody>
                            <c:forEach var="m" items="${eco.byMonth()}">
                                <tr>
                                    <th scope="row" class="nowrap audit-month">${DateTimeFormatter.ofPattern('LLLL yyyy', locale).format(m.firstDay())}</th>
                                    <td class="col-number"><t:money value="${m.passes()}"/></td>
                                    <td class="col-number"><t:money value="${m.fees()}"/></td>
                                    <td class="col-number"><t:money value="${m.rentals()}"/></td>
                                    <td class="col-number"><strong><t:money value="${m.total()}"/></strong></td>
                                </tr>
                            </c:forEach>
                        </tbody>
                        <tfoot>
                            <tr>
                                <th scope="row"><spring:message code="audit.summary.total"/></th>
                                <td class="col-number"><t:money value="${eco.passesRevenue()}"/></td>
                                <td class="col-number"><t:money value="${eco.collectedFees()}"/></td>
                                <td class="col-number"><t:money value="${eco.rentalsRevenue()}"/></td>
                                <td class="col-number"><strong><t:money value="${eco.totalRevenue()}"/></strong></td>
                            </tr>
                        </tfoot>
                    </table>
                </div>
            </section>
        </div>
    </section>

    <%-- Incidencias --%>
    <section class="card audit-section" id="incidents" aria-labelledby="incidents-title">
        <h2 class="audit-section__title" id="incidents-title">
            <span class="kpi-icon kpi-icon--INCIDENT_STATUS" aria-hidden="true"><i class="fa-solid fa-triangle-exclamation"></i></span><spring:message code="audit.summary.incidents"/>
        </h2>
        <dl class="audit-stats">
            <a:stat labelKey="audit.summary.tickets.average" hintKey="audit.summary.tickets.average.hint">
                <a:hours value="${inc.total().averageHours()}"/>
            </a:stat>
            <a:stat labelKey="audit.summary.tickets.opened">${inc.total().opened()}</a:stat>
            <a:stat labelKey="audit.summary.tickets.closed">${inc.total().closed()}</a:stat>
            <a:stat labelKey="audit.summary.tickets.pending" hintKey="audit.summary.tickets.pending.hint">${inc.total().pending()}</a:stat>
        </dl>
        <div class="audit-columns">
            <a:ticket-table rows="${inc.byType()}" titleKey="audit.summary.byType" groupKey="audit.summary.type" kind="type"/>
            <a:ticket-table rows="${inc.byEmployee()}" titleKey="audit.summary.byEmployee" groupKey="audit.summary.employee" kind="employee"/>
        </div>
        <a:ticket-table rows="${inc.byFacility()}" titleKey="audit.summary.byFacility" groupKey="audit.summary.facility" kind="facility"/>
    </section>

    <%-- Uso de las instalaciones --%>
    <section class="card audit-section" id="usage" aria-labelledby="usage-title">
        <h2 class="audit-section__title" id="usage-title">
            <span class="kpi-icon kpi-icon--FACILITY_USAGE" aria-hidden="true"><i class="fa-solid fa-building"></i></span><spring:message code="audit.summary.usage"/>
        </h2>
        <p class="audit-muted"><spring:message code="audit.summary.usage.hint"/></p>
        <div class="table-scroll">
            <table class="data-table audit-summary-table">
                <thead>
                    <tr>
                        <th scope="col"><spring:message code="audit.summary.facility"/></th>
                        <th scope="col"><spring:message code="audit.summary.usage.type"/></th>
                        <th scope="col"><spring:message code="audit.summary.usage.bookType"/></th>
                        <th scope="col" class="col-number"><spring:message code="audit.summary.usage.capacity"/></th>
                        <th scope="col" class="col-number"><spring:message code="audit.summary.usage.uses"/></th>
                        <th scope="col" class="col-number"><spring:message code="audit.summary.usage.hours"/></th>
                        <th scope="col" class="col-number"><spring:message code="audit.summary.usage.occupancy"/></th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="f" items="${summary.usage()}">
                        <tr>
                            <th scope="row"><c:out value="${f.name()}"/></th>
                            <td><spring:message code="facility.${f.type()}" text="${f.type()}"/></td>
                            <td><spring:message code="bookType.${f.bookType()}"/></td>
                            <td class="col-number">${f.capacity()}</td>
                            <td class="col-number">${f.uses()}</td>
                            <td class="col-number">${f.bookedHours()}</td>
                            <td class="col-number">
                                <c:choose>
                                    <c:when test="${empty f.occupancy()}">&mdash;</c:when>
                                    <c:otherwise>
                                        <span class="audit-meter" aria-hidden="true">
                                            <span class="audit-meter__bar" style="width: ${f.occupancy() > 100 ? 100 : f.occupancy()}%"></span>
                                        </span>
                                        ${String.format(locale, "%,.1f %%", f.occupancy())}
                                    </c:otherwise>
                                </c:choose>
                            </td>
                        </tr>
                    </c:forEach>
                </tbody>
            </table>
        </div>
    </section>

    <%-- Reparaciones: las órdenes de reparación --%>
    <section class="card audit-section" id="repairs" aria-labelledby="repairs-title">
        <h2 class="audit-section__title" id="repairs-title">
            <span class="kpi-icon kpi-icon--INCIDENT_RESOLUTION_TIME" aria-hidden="true"><i class="fa-solid fa-screwdriver-wrench"></i></span><spring:message code="audit.summary.repairs"/>
        </h2>
        <p class="audit-muted"><spring:message code="audit.summary.repairs.hint"/></p>
        <dl class="audit-stats">
            <a:stat labelKey="audit.summary.repairs.opened">${rep.total().opened()}</a:stat>
            <a:stat labelKey="audit.summary.repairs.hours">${rep.total().estimatedHours()}</a:stat>
            <a:stat labelKey="audit.summary.repairs.finished">${rep.total().finished()}</a:stat>
            <a:stat labelKey="audit.summary.repairs.cancelled">${rep.total().cancelledBookings()}</a:stat>
        </dl>
        <a:repair-table rows="${rep.byFacility()}" titleKey="audit.summary.byFacility" groupKey="audit.summary.facility" withCancelled="${true}"/>
        <a:repair-table rows="${rep.byEmployee()}" titleKey="audit.summary.repairs.byOpener" groupKey="audit.summary.employee" withCancelled="${false}"/>
    </section>

    <a:export-dialog/>

    <script src="<c:url value='/resources/scripts/audit/summary-tabs.js'/>"></script>
</t:layout>
