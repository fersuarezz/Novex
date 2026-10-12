<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<t:layout titleKey="ticket.detail.titulo">
    <div class="actions actions--between">
        <h1><spring:message code="ticket.detail.titulo"/> #${ticketId}</h1>
        <div class="display-flex align-center justify-center">
            <a class="btn" href="<c:url value='/tickets'/>"><spring:message code="ticket.back"/></a>
        </div>
    </div>

    <h2><spring:message code="ticket.events.titulo"/></h2>
    <c:choose>
        <c:when test="${empty events}">
            <p class="muted"><spring:message code="ticket.events.empty"/></p>
        </c:when>
        <c:otherwise>
            <table>
                <thead>
                    <tr>
                        <th><spring:message code="ticket.event.date"/></th>
                        <th><spring:message code="ticket.event.type"/></th>
                        <th><spring:message code="ticket.event.statusChange"/></th>
                        <th><spring:message code="ticket.event.comment"/></th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="e" items="${events}">
                        <tr>
                            <td><c:out value="${e.createdAt()}"/></td>
                            <td><spring:message code="ticket.event.${e.type()}"/></td>
                            <td>
                                <c:if test="${not empty e.to()}">
                                    <c:if test="${not empty e.from()}">
                                        <spring:message code="ticket.status.${e.from()}"/> &rarr;
                                    </c:if>
                                    <spring:message code="ticket.status.${e.to()}"/>
                                </c:if>
                            </td>
                            <td><c:out value="${e.comment()}"/></td>
                        </tr>
                    </c:forEach>
                </tbody>
            </table>
        </c:otherwise>
    </c:choose>

    <h2><spring:message code="ticket.comment.titulo"/></h2>

    <spring:hasBindErrors name="dto">
        <c:forEach var="err" items="${errors.allErrors}">
            <spring:message message="${err}" var="errMsg"/>
            <t:alert tipo="error" mensaje="${errMsg}"/>
        </c:forEach>
    </spring:hasBindErrors>

    <form method="post" action="<c:url value='/tickets/comment'/>">
        <input type="hidden" name="ticketId" value="${ticketId}">
        <div class="form-field">
            <label for="comment"><spring:message code="ticket.comment"/></label>
            <textarea id="comment" name="comment" rows="3" required></textarea>
        </div>
        <div class="actions actions--right">
            <button type="submit" class="btn btn-primary"><spring:message code="ticket.comment.submit"/></button>
        </div>
    </form>
</t:layout>
