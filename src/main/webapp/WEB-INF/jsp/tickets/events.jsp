<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<t:layout titleKey="ticket.detail.titulo">
    <spring:message code="ticket.type.${ticketType}" var="typeName"/>
    <div class="page-header">
        <h1><spring:message code="ticket.list.titulo"/></h1>
        <a class="btn" href="<c:url value='/tickets'/>"><spring:message code="ticket.back"/></a>
    </div>
    <p class="page-header__subtitle">
        <c:choose>
            <c:when test="${empty facilityName}"><c:out value="${typeName}"/></c:when>
            <c:otherwise>
                <spring:message code="ticket.detail.summary" htmlEscape="true">
                    <spring:argument value="${typeName}"/>
                    <spring:argument value="${facilityName}"/>
                </spring:message>
            </c:otherwise>
        </c:choose>
    </p>

    <c:if test="${not empty errorKey}">
        <spring:message code="${errorKey}" var="errorMsg"/>
        <t:alert tipo="error" mensaje="${errorMsg}"/>
    </c:if>

    <%-- Orden en curso o programada: bloquea la instalación en su periodo y cualquier cambio en la incidencia --%>
    <c:if test="${not empty repairOrder}">
        <c:set var="canCloseRepair" value="${isAssignee or currentRoles.contains('ADMIN')}"/>
        <section class="card detail-card repair-panel">
            <header class="card-header">
                <h2 class="card-title"><spring:message code="repair.titulo"/></h2>
                <span class="chip chip--warning"><spring:message code="repair.state.${inRepair ? 'IN_PROGRESS' : 'SCHEDULED'}"/></span>
            </header>
            <dl class="detail-list">
                <dt><spring:message code="repair.actions"/></dt>
                <dd><c:out value="${repairOrder.actions()}"/></dd>

                <dt><spring:message code="repair.startsAt"/></dt>
                <dd><t:datetime-label value="${repairOrder.startsAt()}"/></dd>

                <dt><spring:message code="repair.expectedEnd"/></dt>
                <dd><t:datetime-label value="${repairOrder.expectedEndAt()}"/></dd>
            </dl>
            <div class="actions">
                <t:repair-actions hasOrder="true" canManage="${isAssignee}" canClose="${canCloseRepair}"/>
            </div>
        </section>
        <c:if test="${canCloseRepair}">
            <spring:message code="repair.close.confirm" var="closeConfirm" htmlEscape="true"/>
            <form id="repair-close-form" method="post" action="<c:url value='/tickets/${ticketId}/repair/close'/>"
                  data-repair-close-form data-confirm="${closeConfirm}"></form>
        </c:if>
    </c:if>

    <c:if test="${currentRoles.contains('ADMIN')}">
        <div class="toolbar">
            <form method="post" action="<c:url value='/tickets/${ticketId}/admin/reassign'/>">
                <label for="assigneeId"><spring:message code="ticket.admin.assignee"/></label>
                <select id="assigneeId" name="assigneeId" onchange="this.form.submit()"
                        ${ticketStatus == 'CLOSED' or not empty repairOrder ? 'disabled' : ''}>
                    <option value="" ${empty assigneeId ? 'selected' : ''}><spring:message code="ticket.admin.unassigned"/></option>
                    <c:forEach var="emp" items="${employees}">
                        <option value="${emp.id()}" ${emp.id() == assigneeId ? 'selected' : ''}>
                            <c:out value="${emp.name()} ${emp.surname()}"/>
                        </option>
                    </c:forEach>
                </select>
            </form>

            <form method="post" action="<c:url value='/tickets/${ticketId}/admin/status'/>">
                <label for="status"><spring:message code="ticket.admin.status"/></label>
                <select id="status" name="status" onchange="this.form.submit()"
                        ${ticketStatus == 'CLOSED' or not empty repairOrder ? 'disabled' : ''}>
                    <%-- "En reparación" se muestra pero no se puede elegir: lo marca la orden --%>
                    <c:if test="${inRepair}">
                        <option selected><spring:message code="ticket.status.IN_REPAIR"/></option>
                    </c:if>
                    <c:forEach var="s" items="${ticketStatuses}">
                        <option value="${s}" ${s == ticketStatus and not inRepair ? 'selected' : ''}><spring:message code="ticket.status.${s}"/></option>
                    </c:forEach>
                </select>
            </form>
        </div>
    </c:if>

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
                        <%-- Apertura de una orden de reparación: tarjeta con las acciones y el periodo --%>
                        <c:when test="${e.type() == 'REPAIR_OPENED'}">
                            <li class="timeline-item">
                                <span class="timeline-icon timeline-icon--${e.type()}" aria-hidden="true">
                                    <i class="fa-solid fa-screwdriver-wrench"></i>
                                </span>
                                <article class="timeline-card">
                                    <header class="timeline-card-header">
                                        <strong><c:out value="${actorName}"/></strong>
                                        <spring:message code="ticket.event.action.${e.type()}"/>
                                        <span class="muted">· <t:datetime-label value="${e.createdAt()}"/></span>
                                    </header>
                                    <div class="timeline-card-body">
                                        <p class="timeline-comment"><c:out value="${e.comment()}"/></p>
                                        <p class="timeline-meta">
                                            <spring:message code="repair.startsAt"/>: <t:datetime-label value="${e.repairStartsAt()}"/>
                                            · <spring:message code="repair.expectedEnd"/>: <t:datetime-label value="${e.repairEndsAt()}"/>
                                            · <spring:message code="ticket.event.repairHours" arguments="${e.repairHours()}"/>
                                        </p>
                                    </div>
                                </article>
                            </li>
                        </c:when>

                        <%-- Resto de eventos de la orden de reparación: línea compacta --%>
                        <c:when test="${e.type() == 'REPAIR_EXTENDED' or e.type() == 'REPAIR_CLOSED'
                                        or e.type() == 'REPAIR_STARTED' or e.type() == 'REPAIR_FINISHED'}">
                            <li class="timeline-item timeline-item--compact">
                                <span class="timeline-icon timeline-icon--${e.type()}" aria-hidden="true">
                                    <c:choose>
                                        <c:when test="${e.type() == 'REPAIR_EXTENDED'}"><i class="fa-solid fa-clock-rotate-left"></i></c:when>
                                        <c:when test="${e.type() == 'REPAIR_STARTED'}"><i class="fa-solid fa-play"></i></c:when>
                                        <c:otherwise><i class="fa-solid fa-flag-checkered"></i></c:otherwise>
                                    </c:choose>
                                </span>
                                <p class="timeline-text">
                                    <strong><c:out value="${actorName}"/></strong>
                                    <spring:message code="ticket.event.action.${e.type()}"/>
                                    <c:if test="${e.type() == 'REPAIR_EXTENDED'}">
                                        <span class="muted">
                                            (<spring:message code="ticket.event.repairHours" arguments="${e.repairHours()}"/>,
                                            <spring:message code="repair.expectedEnd"/>: <t:datetime-label value="${e.repairEndsAt()}"/>)
                                        </span>
                                    </c:if>
                                    <span class="muted">· <t:datetime-label value="${e.createdAt()}"/></span>
                                </p>
                            </li>
                        </c:when>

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
                                    <c:set var="unassigned" value="${e.type() == 'ASSIGNED' and empty e.newAssigneeId()}"/>
                                    <spring:message code="ticket.event.action.${unassigned ? 'UNASSIGNED' : e.type()}"/>
                                    <c:choose>
                                        <c:when test="${unassigned}">
                                            <c:set var="previous" value="${users[e.previousAssigneeId()]}"/>
                                            <strong><c:out value="${previous.name()} ${previous.surname()}"/></strong>
                                        </c:when>
                                        <c:when test="${e.type() == 'ASSIGNED'}">
                                            <c:set var="assignee" value="${users[e.newAssigneeId()]}"/>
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

    <%-- Una incidencia cerrada o con una orden de reparación en curso o programada no admite comentarios ni cambios de estado --%>
    <c:if test="${ticketStatus != 'CLOSED' and empty repairOrder}">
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
        <div class="actions actions--between">
            <div class="actions__group">
                <t:repair-actions hasOrder="false" canManage="${isAssignee}" canClose="false"/>
            </div>
            <div class="actions__group">
                <%-- Solo el asignado puede cerrar o pedir información --%>
                <c:if test="${isAssignee}">
                    <%-- Si ya se está esperando respuesta, no tiene sentido volver a pedirla --%>
                    <c:if test="${ticketStatus != 'PENDING_RESPONSE'}">
                        <button type="submit" class="btn" formaction="<c:url value='/tickets/${ticketId}/request-info'/>">
                            <spring:message code="ticket.comment.requestInfo"/>
                        </button>
                    </c:if>
                    <button type="submit" class="btn" formaction="<c:url value='/tickets/${ticketId}/close'/>">
                        <spring:message code="ticket.comment.close"/>
                    </button>
                </c:if>
                <button type="submit" class="btn btn-primary"><spring:message code="ticket.comment.submit"/></button>
            </div>
        </div>
    </form>

    </c:if>

    <c:if test="${isAssignee and ticketStatus != 'CLOSED'}">
        <spring:message code="repair.confirm.one" var="confirmOne" htmlEscape="true"/>
        <spring:message code="repair.confirm.many" var="confirmMany" htmlEscape="true"/>
        <spring:message code="error.repair.actionsRequired" var="actionsRequired" htmlEscape="true"/>
        <c:choose>
            <c:when test="${empty repairOrder}">
                <t:modal id="repair-modal" titleKey="repair.new.titulo">
                    <form method="post" action="<c:url value='/tickets/${ticketId}/repair'/>"
                          data-repair-form data-preview-url="<c:url value='/tickets/${ticketId}/repair/preview'/>"
                          data-confirm-one="${confirmOne}" data-confirm-many="${confirmMany}">
                        <p class="muted"><spring:message code="repair.new.help"/></p>
                        <div class="form-field">
                            <label for="startsAt"><spring:message code="repair.startsAt"/></label>
                            <input type="datetime-local" id="startsAt" name="startsAt"
                                   value="${repairDefaultStart}" min="${repairDefaultStart}" required/>
                        </div>
                        <div class="form-field">
                            <label for="estimatedHours"><spring:message code="repair.estimatedHours"/></label>
                            <input type="number" id="estimatedHours" name="estimatedHours" min="1" max="999" step="1" required/>
                        </div>
                        <div class="form-field">
                            <label for="actions"><spring:message code="repair.actions"/></label>
                            <textarea id="actions" name="actions" rows="4" required
                                      data-required-text="${actionsRequired}"></textarea>
                        </div>
                        <div class="actions actions--between">
                            <button type="button" class="btn" data-modal-close><spring:message code="common.cancel"/></button>
                            <button type="submit" class="btn btn-primary"><spring:message code="repair.new.submit"/></button>
                        </div>
                    </form>
                </t:modal>
            </c:when>
            <c:otherwise>
                <t:modal id="repair-extend-modal" titleKey="repair.extend">
                    <form method="post" action="<c:url value='/tickets/${ticketId}/repair/extend'/>"
                          data-repair-form data-preview-url="<c:url value='/tickets/${ticketId}/repair/extend/preview'/>"
                          data-confirm-one="${confirmOne}" data-confirm-many="${confirmMany}">
                        <div class="form-field">
                            <label for="extendHours"><spring:message code="repair.extend.hours"/></label>
                            <input type="number" id="extendHours" name="estimatedHours" min="${repairOrder.estimatedHours() + 1}"
                                   max="999" step="1" value="${repairOrder.estimatedHours() + 1}" required/>
                        </div>
                        <div class="actions actions--between">
                            <button type="button" class="btn" data-modal-close><spring:message code="common.cancel"/></button>
                            <button type="submit" class="btn btn-primary"><spring:message code="repair.extend.submit"/></button>
                        </div>
                    </form>
                </t:modal>
            </c:otherwise>
        </c:choose>

    </c:if>

    <c:if test="${(isAssignee and ticketStatus != 'CLOSED') or (not empty repairOrder and canCloseRepair)}">
        <t:modal id="confirm-modal" titleKey="modal.confirm.title">
            <jsp:attribute name="actions">
                <button type="submit" class="btn" value="cancel" autofocus><spring:message code="common.cancel"/></button>
                <button type="submit" class="btn btn-primary" value="accept"><spring:message code="common.confirm"/></button>
            </jsp:attribute>
            <jsp:body>
                <p data-modal-message></p>
            </jsp:body>
        </t:modal>

        <script src="<c:url value='/resources/scripts/modal.js'/>"></script>
        <script src="<c:url value='/resources/scripts/tickets/repair.js'/>"></script>
    </c:if>
</t:layout>
