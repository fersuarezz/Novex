<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<t:layout titleKey="measurement.history.title">
    <div class="page-header">
        <div>
            <h1><spring:message code="measurement.history.title"/></h1>
            <p class="muted"><c:out value="${facility.name()}"/></p>
        </div>
        <a class="btn" href="<c:url value='/facilities'><c:param name='type' value='POOL'/></c:url>">
            <spring:message code="common.back"/></a>
    </div>

    <div class="table-card">
        <c:choose>
            <c:when test="${empty measurements}">
                <p class="empty-state"><spring:message code="measurement.history.empty"/></p>
            </c:when>
            <c:otherwise>
                <table class="data-table">
                    <thead>
                        <tr>
                            <th><spring:message code="measurement.history.date"/></th>
                            <th><spring:message code="measurement.ph"/></th>
                            <th><spring:message code="measurement.freeChlorine"/></th>
                            <th><spring:message code="measurement.alcalinity"/></th>
                            <th><spring:message code="measurement.cyanuricAcid"/></th>
                            <th><spring:message code="measurement.calciumHardness"/></th>
                            <th><spring:message code="measurement.history.measuredBy"/></th>
                            <th><spring:message code="measurement.history.ticket"/></th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:forEach var="m" items="${measurements}">
                            <tr>
                                <td class="nowrap"><t:datetime-label value="${m.measuredAt()}"/></td>
                                <td>${m.ph()}</td>
                                <td>${m.freeChlorine()}</td>
                                <td>${m.alcalinity()}</td>
                                <td>${m.cyanuricAcid()}</td>
                                <td>${m.calciumHardness()}</td>
                                <td><c:out value="${m.measuredBy()}"/></td>
                                <td>
                                    <c:choose>
                                        <c:when test="${not empty m.ticketId()}">
                                            <a class="chip chip--warning" href="<c:url value='/tickets/${m.ticketId()}'/>">
                                                <i class="fa-solid fa-triangle-exclamation" aria-hidden="true"></i>
                                                #${m.ticketId()}</a>
                                        </c:when>
                                        <c:otherwise>
                                            <span class="muted"><spring:message code="measurement.history.noTicket"/></span>
                                        </c:otherwise>
                                    </c:choose>
                                </td>
                            </tr>
                        </c:forEach>
                    </tbody>
                </table>
            </c:otherwise>
        </c:choose>
    </div>
</t:layout>
