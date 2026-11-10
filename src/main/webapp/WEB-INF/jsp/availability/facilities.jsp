<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>

<%-- Valor del enum AvailabilityView: lo usa employee-row.jspf para que el detalle sepa a qué vista volver --%>
<c:set var="currentView" value="FACILITIES"/>

<t:layout titleKey="availability.facilities.title">
    <div class="page-header">
        <h1><spring:message code="availability.facilities.title"/></h1>
    </div>
    <t:availability-toolbar active="facilities" instant="${instant}"/>

    <c:choose>
        <c:when test="${empty instant}">
            <div class="card empty-state">
                <i class="fa-regular fa-calendar-check empty-state__icon empty-state__icon--muted" aria-hidden="true"></i>
                <p><spring:message code="availability.select-prompt"/></p>
            </div>
        </c:when>
        <c:otherwise>
            <div class="card-grid">
                <c:forEach var="facility" items="${facilities}">
                    <section class="card">
                        <header class="card-header card-header--stacked">
                            <h2 class="card-title" title="<c:out value='${facility.name()}'/>"><c:out value="${facility.name()}"/></h2>
                            <c:if test="${not empty facility.employees()}">
                                <span class="card-counter">
                                    <spring:message code="availability.available-count"
                                                    arguments="${facility.availableCount()}|${facility.employees().size()}"
                                                    argumentSeparator="|"/>
                                </span>
                            </c:if>
                        </header>
                        <c:if test="${not empty facility.employees()}">
                            <span class="balance-bar availability-bar" aria-hidden="true">
                                <span style="width: ${facility.availableCount() * 100 / facility.employees().size()}%"></span>
                            </span>
                        </c:if>
                        <c:choose>
                            <c:when test="${facility.teamId() == null}">
                                <p class="muted-note"><spring:message code="availability.no-team"/></p>
                            </c:when>
                            <c:when test="${empty facility.employees()}">
                                <p class="muted-note"><spring:message code="availability.empty"/></p>
                            </c:when>
                            <c:otherwise>
                                <ul class="employee-list">
                                    <c:forEach var="employeeStatus" items="${facility.employees()}">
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
