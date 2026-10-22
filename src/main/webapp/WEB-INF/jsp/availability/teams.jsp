<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>

<%-- Valor del enum AvailabilityView: lo usa employee-row.jspf para que el detalle sepa a qué vista volver --%>
<c:set var="currentView" value="TEAMS"/>

<t:layout titleKey="availability.teams.title">
    <div class="page-header">
        <h1><spring:message code="availability.teams.title"/></h1>
    </div>
    <t:availability-toolbar active="teams" instant="${instant}"/>

    <c:choose>
        <c:when test="${empty instant}">
            <p class="alert info"><spring:message code="availability.select-prompt"/></p>
        </c:when>
        <c:otherwise>
            <div class="card-grid">
                <c:forEach var="team" items="${teams}">
                    <section class="card">
                        <header class="card-header">
                            <h2 class="card-title"><c:out value="${team.name()}"/></h2>
                            <c:if test="${not empty team.employees()}">
                                <span class="card-counter">
                                    <spring:message code="availability.available-count"
                                                    arguments="${team.availableCount()}|${team.employees().size()}"
                                                    argumentSeparator="|"/>
                                </span>
                            </c:if>
                        </header>
                        <c:choose>
                            <c:when test="${empty team.employees()}">
                                <p class="muted-note"><spring:message code="availability.empty"/></p>
                            </c:when>
                            <c:otherwise>
                                <ul class="employee-list">
                                    <c:forEach var="employeeStatus" items="${team.employees()}">
                                        <%@ include file="employee-row.jspf" %>
                                    </c:forEach>
                                </ul>
                            </c:otherwise>
                        </c:choose>
                    </section>
                </c:forEach>
            </div>
        </c:otherwise>
    </c:choose>
</t:layout>
