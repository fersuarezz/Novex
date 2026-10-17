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
            <ol class="timeline">
                <c:forEach var="e" items="${events}">
                    <%-- Autor del evento; sin autor se muestra "Sistema" --%>
                    <c:set var="actor" value="${empty e.actorId() ? null : users[e.actorId()]}"/>
                    <c:choose>
                        <c:when test="${not empty actor}">
                            <c:set var="actorName" value="${actor.name()} ${actor.surname()}"/>
                        </c:when>
                        <c:otherwise>
                            <spring:message code="ticket.event.system" var="actorName"/>
                        </c:otherwise>
                    </c:choose>

                    <c:choose>
                        <%-- Eventos con texto: tarjeta tipo comentario --%>
                        <c:when test="${e.type() == 'CREATED' or e.type() == 'REPORTED' or e.type() == 'COMMENTED'}">
                            <li class="timeline-item">
                                <span class="timeline-icon timeline-icon--${e.type()}" aria-hidden="true">
                                    <c:choose>
                                        <c:when test="${e.type() == 'CREATED'}"><i class="fa-solid fa-circle-dot"></i></c:when>
                                        <c:when test="${e.type() == 'REPORTED'}"><i class="fa-solid fa-rotate-right"></i></c:when>
                                        <c:otherwise><i class="fa-regular fa-comment"></i></c:otherwise>
                                    </c:choose>
                                </span>
                                <article class="timeline-card">
                                    <header class="timeline-card-header">
                                        <strong><c:out value="${actorName}"/></strong>
                                        <spring:message code="ticket.event.action.${e.type()}"/>
                                        <span class="muted">· <t:datetime-label value="${e.createdAt()}"/></span>
                                    </header>
                                    <div class="timeline-card-body">
                                        <c:choose>
                                            <c:when test="${not empty e.comment()}">
                                                <p class="timeline-comment"><c:out value="${e.comment()}"/></p>
                                            </c:when>
                                            <c:otherwise>
                                                <p class="muted-note"><spring:message code="ticket.event.noDescription"/></p>
                                            </c:otherwise>
                                        </c:choose>
                                        <c:if test="${not empty e.poolMeasurementId()}">
                                            <p class="timeline-meta">
                                                <spring:message code="ticket.event.poolMeasurement" arguments="${e.poolMeasurementId()}"/>
                                            </p>
                                        </c:if>
                                        <c:if test="${e.type() == 'COMMENTED' and not empty e.from() and e.from() != e.to()}">
                                            <p class="timeline-meta">
                                                <i class="fa-solid fa-arrow-right-arrow-left" aria-hidden="true"></i>
                                                <spring:message code="ticket.event.statusChangedFrom"/>
                                                <span class="chip"><spring:message code="ticket.status.${e.from()}"/></span>
                                                &rarr;
                                                <span class="chip chip--primary"><spring:message code="ticket.status.${e.to()}"/></span>
                                            </p>
                                        </c:if>
                                    </div>
                                </article>
                            </li>
                        </c:when>

                        <%-- Eventos sin texto: línea compacta --%>
                        <c:otherwise>
                            <li class="timeline-item timeline-item--compact">
                                <span class="timeline-icon timeline-icon--${e.type()}" aria-hidden="true">
                                    <c:choose>
                                        <c:when test="${e.type() == 'ASSIGNED'}"><i class="fa-solid fa-user-plus"></i></c:when>
                                        <c:when test="${e.type() == 'CLOSED'}"><i class="fa-solid fa-check"></i></c:when>
                                        <c:otherwise><i class="fa-solid fa-arrow-right-arrow-left"></i></c:otherwise>
                                    </c:choose>
                                </span>
                                <p class="timeline-text">
                                    <strong><c:out value="${actorName}"/></strong>
                                    <spring:message code="ticket.event.action.${e.type()}"/>
                                    <c:choose>
                                        <c:when test="${e.type() == 'ASSIGNED'}">
                                            <c:set var="assignee" value="${empty e.newAssigneeId() ? null : users[e.newAssigneeId()]}"/>
                                            <strong><c:out value="${assignee.name()} ${assignee.surname()}"/></strong>
                                            <c:if test="${not empty e.previousAssigneeId()}">
                                                <c:set var="previous" value="${users[e.previousAssigneeId()]}"/>
                                                <span class="muted">
                                                    (<spring:message code="ticket.event.previousAssignee"/>
                                                    <c:out value="${previous.name()} ${previous.surname()}"/>)
                                                </span>
                                            </c:if>
                                        </c:when>
                                        <%-- El cierre ya se explica con su texto, sin chips de estado --%>
                                        <c:when test="${e.type() == 'STATUS_CHANGED'}">
                                            <c:if test="${not empty e.from()}">
                                                <span class="chip"><spring:message code="ticket.status.${e.from()}"/></span>
                                                &rarr;
                                            </c:if>
                                            <c:if test="${not empty e.to()}">
                                                <span class="chip chip--primary"><spring:message code="ticket.status.${e.to()}"/></span>
                                            </c:if>
                                        </c:when>
                                    </c:choose>
                                    <span class="muted">· <t:datetime-label value="${e.createdAt()}"/></span>
                                </p>
                            </li>
                        </c:otherwise>
                    </c:choose>
                </c:forEach>
            </ol>
        </c:otherwise>
    </c:choose>

    <%-- Una incidencia cerrada no admite comentarios ni cambios de estado --%>
    <c:if test="${ticketStatus != 'CLOSED'}">
    <h2><spring:message code="ticket.comment.titulo"/></h2>

    <spring:hasBindErrors name="dto">
        <c:forEach var="err" items="${errors.allErrors}">
            <spring:message message="${err}" var="errMsg"/>
            <t:alert tipo="error" mensaje="${errMsg}"/>
        </c:forEach>
    </spring:hasBindErrors>

    <form method="post" action="<c:url value='/tickets/${ticketId}/comment'/>">
        <div class="form-field">
            <label for="comment"><spring:message code="ticket.comment"/></label>
            <textarea id="comment" name="comment" rows="3" required><c:out value="${dto.comment()}"/></textarea>
        </div>
        <div class="actions actions--right">
            <%-- Solo el asignado puede cerrar o pedir información --%>
            <c:if test="${isAssignee}">
                <button type="submit" class="btn" formaction="<c:url value='/tickets/${ticketId}/request-info'/>">
                    <spring:message code="ticket.comment.requestInfo"/>
                </button>
                <button type="submit" class="btn" formaction="<c:url value='/tickets/${ticketId}/close'/>">
                    <spring:message code="ticket.comment.close"/>
                </button>
            </c:if>
            <button type="submit" class="btn btn-primary"><spring:message code="ticket.comment.submit"/></button>
        </div>
    </form>
    </c:if>
</t:layout>
