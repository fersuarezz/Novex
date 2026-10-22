<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<t:layout titleKey="team.new.title">
    <div class="page-header">
        <h1><spring:message code="team.new.title"/></h1>
    </div>

    <c:if test="${not empty error}">
        <t:alert tipo="error" mensaje="${error}"/>
    </c:if>

    <form method="post" action="<c:url value='/teams'/>" class="team-form">
        <div class="form-field">
            <label for="name"><spring:message code="team.name"/></label>
            <input type="text" id="name" name="name" maxlength="100" required value="<c:out value='${team.name()}'/>">
        </div>

        <fieldset>
            <legend><spring:message code="team.new.employees"/></legend>
            <c:choose>
                <c:when test="${empty employees}">
                    <p class="muted"><spring:message code="team.new.noEmployees"/></p>
                </c:when>
                <c:otherwise>
                    <table class="data-table">
                        <thead>
                            <tr>
                                <th></th>
                                <th><spring:message code="team.employee"/></th>
                                <th><spring:message code="team.schedule"/></th>
                            </tr>
                        </thead>
                        <tbody>
                            <c:forEach var="e" items="${employees}">
                                <c:set var="emp" value="${e.employee()}"/>
                                <tr>
                                    <td>
                                        <input type="checkbox" id="emp-${emp.id()}" name="employeeIds" value="${emp.id()}"
                                               ${team.employeeIds().contains(emp.id()) ? 'checked' : ''}>
                                    </td>
                                    <td>
                                        <label for="emp-${emp.id()}"><c:out value="${emp.name()} ${emp.surname()}"/></label>
                                    </td>
                                    <td>
                                        <c:choose>
                                            <c:when test="${empty e.workdays()}">
                                                <span class="muted"><spring:message code="workday.none"/></span>
                                            </c:when>
                                            <c:otherwise>
                                                <ul class="plain-list">
                                                    <c:forEach var="w" items="${e.workdays()}">
                                                        <li>
                                                            <c:forEach var="d" items="${w.activeDays()}" varStatus="s">
                                                                <spring:message code="day.short.${d}"/>${s.last ? '' : ','}
                                                            </c:forEach>
                                                            &middot; ${w.startHour()}
                                                            &middot; <spring:message code="workday.${w.type()}"/>
                                                        </li>
                                                    </c:forEach>
                                                </ul>
                                            </c:otherwise>
                                        </c:choose>
                                    </td>
                                </tr>
                            </c:forEach>
                        </tbody>
                    </table>
                </c:otherwise>
            </c:choose>
        </fieldset>

        <fieldset>
            <legend><spring:message code="team.new.facilities"/></legend>
            <c:choose>
                <c:when test="${empty facilities}">
                    <p class="muted"><spring:message code="team.new.noFacilities"/></p>
                </c:when>
                <c:otherwise>
                    <ul class="plain-list">
                        <c:forEach var="f" items="${facilities}">
                            <li>
                                <input type="checkbox" id="fac-${f.id()}" name="facilityIds" value="${f.id()}"
                                       ${team.facilityIds().contains(f.id()) ? 'checked' : ''}>
                                <label for="fac-${f.id()}">
                                    <c:out value="${f.name()}"/>
                                    <span class="muted">(<spring:message code="facility.${f.type()}"/>)</span>
                                </label>
                            </li>
                        </c:forEach>
                    </ul>
                </c:otherwise>
            </c:choose>
        </fieldset>

        <section class="coverage"
                 data-url="<c:url value='/api/teams/coverage'/>"
                 data-covered-msg="<spring:message code='team.coverage.covered' htmlEscape='true'/>"
                 data-uncovered-msg="<spring:message code='team.coverage.uncovered' htmlEscape='true'/>"
                 data-ok-msg="<spring:message code='team.coverage.ok' htmlEscape='true'/>"
                 data-ko-msg="<spring:message code='team.coverage.ko' htmlEscape='true'/>"
                 data-error-msg="<spring:message code='error.unexpected' htmlEscape='true'/>">
            <h2><spring:message code="team.coverage.title"/></h2>
            <p class="muted">
                <spring:message code="team.coverage.help"
                                arguments="${openingHours.start()},${openingHours.end()}"/>
            </p>
            <div class="table-card">
                <table class="data-table">
                    <thead>
                        <tr>
                            <th><spring:message code="team.coverage.day"/></th>
                            <th><spring:message code="team.coverage.status"/></th>
                            <th><spring:message code="team.coverage.gaps"/></th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:forEach var="d" items="${openingDays}">
                            <tr data-day="${d}">
                                <td><spring:message code="day.${d}"/></td>
                                <td class="coverage-status">&mdash;</td>
                                <td class="coverage-gaps"></td>
                            </tr>
                        </c:forEach>
                    </tbody>
                </table>
            </div>
            <p class="coverage-summary"></p>
        </section>

        <div class="actions actions--right">
            <a class="btn" href="<c:url value='/teams'/>"><spring:message code="common.cancel"/></a>
            <button type="submit" class="btn btn-primary"><spring:message code="team.create"/></button>
        </div>
    </form>

    <script src="<c:url value='/resources/scripts/teams/coverage.js'/>"></script>
</t:layout>
