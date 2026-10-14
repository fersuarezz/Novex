<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<t:layout titleKey="ticket.list.titulo">
    <div class="actions actions--between">
        <h1><spring:message code="ticket.list.titulo"/></h1>
        <div class="display-flex align-center justify-center">
            <a class="btn btn-primary" href="<c:url value='/tickets/new'/>"><spring:message code="ticket.new"/></a>
        </div>
    </div>

    <c:choose>
        <c:when test="${empty tickets}">
            <p class="muted"><spring:message code="ticket.list.empty"/></p>
        </c:when>
        <c:otherwise>
            <table>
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
                        <tr>
                            <td><a href="<c:url value='/tickets/${ticket.id()}'/>">#${ticket.id()}</a></td>
                            <td><spring:message code="ticket.type.${ticket.type()}"/></td>
                            <td><spring:message code="ticket.status.${ticket.status()}"/></td>
                            <td><c:out value="${facilityNames[ticket.facilityId()]}" default="#${ticket.facilityId()}"/></td>
                            <td><t:date-label value="${ticket.openedOn()}"/></td>
                        </tr>
                    </c:forEach>
                </tbody>
            </table>
        </c:otherwise>
    </c:choose>
</t:layout>
