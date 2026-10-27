<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>

<t:layout titleKey="team.new.title">
    <div class="page-header">
        <h1><spring:message code="team.new.title"/></h1>
    </div>

    <c:if test="${not empty error}">
        <t:alert tipo="error" mensaje="${error}"/>
    </c:if>

    <form method="post" action="<c:url value='/teams'/>" class="team-form">
        <section class="form-card">
            <label class="form-field">
                <spring:message code="team.name"/>
                <input type="text" id="name" name="name" maxlength="100" required autocomplete="off"
                       value="<c:out value='${team.name()}'/>">
            </label>
        </section>

        <section class="form-card" aria-labelledby="team-employees-title">
            <h2 id="team-employees-title" class="form-card__title">
                <i class="fa-solid fa-users" aria-hidden="true"></i>
                <spring:message code="team.new.employees"/>
            </h2>
            <c:choose>
                <c:when test="${empty employees}">
                    <p class="muted-note"><spring:message code="team.new.noEmployees"/></p>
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
                                        <label class="row-link person" for="emp-${emp.id()}">
                                            <span class="avatar" aria-hidden="true"><c:out value="${fn:toUpperCase(fn:substring(emp.name(), 0, 1))}${fn:toUpperCase(fn:substring(emp.surname(), 0, 1))}"/></span>
                                            <span><c:out value="${emp.name()} ${emp.surname()}"/></span>
                                        </label>
                                    </td>
                                    <td>
                                        <c:choose>
                                            <c:when test="${empty e.workdays()}">
                                                <span class="muted"><spring:message code="workday.none"/></span>
                                            </c:when>
                                            <c:otherwise>
                                                <ul class="plain-list schedule-list">
                                                    <c:forEach var="w" items="${e.workdays()}">
                                                        <li>
                                                            <span class="chip chip--primary"><c:forEach var="d" items="${w.activeDays()}" varStatus="s"><spring:message code="day.short.${d}"/>${s.last ? '' : ' · '}</c:forEach></span>
                                                            <span class="muted">${w.startHour()} &middot; <spring:message code="workday.${w.type()}"/></span>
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
        </section>

        <section class="form-card" aria-labelledby="team-facilities-title">
            <h2 id="team-facilities-title" class="form-card__title">
                <i class="fa-solid fa-building" aria-hidden="true"></i>
                <spring:message code="team.new.facilities"/>
            </h2>
            <c:choose>
                <c:when test="${empty facilities}">
                    <p class="muted-note"><spring:message code="team.new.noFacilities"/></p>
                </c:when>
                <c:otherwise>
                    <ul class="choice-grid">
                        <c:forEach var="f" items="${facilities}">
                            <li>
                                <label class="choice">
                                    <input type="checkbox" name="facilityIds" value="${f.id()}"
                                           ${team.facilityIds().contains(f.id()) ? 'checked' : ''}>
                                    <span class="choice__body">
                                        <span class="cell-primary"><c:out value="${f.name()}"/></span>
                                        <span class="cell-secondary"><spring:message code="facility.${f.type().name()}" text="${f.type().name()}"/></span>
                                    </span>
                                </label>
                            </li>
                        </c:forEach>
                    </ul>
                </c:otherwise>
            </c:choose>
        </section>

        <section class="form-card coverage"
                 aria-labelledby="team-coverage-title"
                 data-url="<c:url value='/api/teams/coverage'/>"
                 data-covered-msg="<spring:message code='team.coverage.covered' htmlEscape='true'/>"
                 data-uncovered-msg="<spring:message code='team.coverage.uncovered' htmlEscape='true'/>"
                 data-ok-msg="<spring:message code='team.coverage.ok' htmlEscape='true'/>"
                 data-ko-msg="<spring:message code='team.coverage.ko' htmlEscape='true'/>"
                 data-error-msg="<spring:message code='error.unexpected' htmlEscape='true'/>">
            <h2 id="team-coverage-title" class="form-card__title">
                <i class="fa-solid fa-shield-halved" aria-hidden="true"></i>
                <spring:message code="team.coverage.title"/>
            </h2>
            <p class="form-card__help">
                <spring:message code="team.coverage.help"
                                arguments="${openingHours.start()},${openingHours.end()}"/>
            </p>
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
            <p class="coverage-summary"></p>
        </section>

        <div class="actions actions--right form-actions-bar">
            <a class="btn" href="<c:url value='/teams'/>"><spring:message code="common.cancel"/></a>
            <button type="submit" class="btn btn-primary"><spring:message code="team.create"/></button>
        </div>
    </form>

    <script src="<c:url value='/resources/scripts/teams/coverage.js'/>"></script>
</t:layout>
