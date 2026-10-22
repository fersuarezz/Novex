<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<t:layout titleKey="ticket.list.titulo">
    <div class="page-header">
        <h1><spring:message code="ticket.list.titulo"/></h1>
        <a class="btn btn-primary" href="<c:url value='/tickets/new'/>"><spring:message code="ticket.new"/></a>
    </div>

    <div class="table-card">
        <c:choose>
            <c:when test="${empty tickets}">
                <p class="empty-state"><spring:message code="ticket.list.empty"/></p>
            </c:when>
            <c:otherwise>
                <table class="data-table">
                    <thead>
                        <tr>
                            <th><spring:message code="ticket.id"/></th>
                            <th><spring:message code="ticket.type"/></th>
                            <th><spring:message code="ticket.status"/></th>
                            <th><spring:message code="ticket.facility"/></th>
                            <th><spring:message code="ticket.openedOn"/></th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:forEach var="ticket" items="${tickets}">
                            <c:choose>
                                <c:when test="${ticket.status() == 'ASSIGNED'}"><c:set var="statusChip" value="chip--primary"/></c:when>
                                <c:when test="${ticket.status() == 'PENDING_RESPONSE'}"><c:set var="statusChip" value="chip--warning"/></c:when>
                                <c:otherwise><c:set var="statusChip" value=""/></c:otherwise>
                            </c:choose>
                            <tr class="${ticket.status() == 'CLOSED' ? 'is-past' : ''}">
                                <td class="nowrap">
                                    <a class="cell-primary row-link" href="<c:url value='/tickets/${ticket.id()}'/>">#${ticket.id()}</a>
                                </td>
                                <td><spring:message code="ticket.type.${ticket.type()}"/></td>
                                <td class="col-chip">
                                    <span class="chip ${statusChip}">
                                        <spring:message code="ticket.status.${ticket.status()}"/>
                                    </span>
                                </td>
                                <td><c:out value="${facilityNames[ticket.facilityId()]}" default="#${ticket.facilityId()}"/></td>
                                <td class="nowrap"><t:date-label value="${ticket.openedOn()}"/></td>
                            </tr>
                        </c:forEach>
                    </tbody>
                </table>
            </c:otherwise>
        </c:choose>
    </div>
</t:layout>
