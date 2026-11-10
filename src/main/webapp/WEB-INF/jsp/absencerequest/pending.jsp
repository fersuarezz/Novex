<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<%--
    Solicitudes de ausencia pendientes, para el administrador.

    Modelo esperado:
      pending   List<PendingAbsenceDto>  request() (AbsenceRequestDto), employee() (EmployeeDto),
                                         teamName() (null si no tiene equipo)
      mensajeOk String                   aviso de exito (flash)
      errorKey  String                   clave del mensaje de error

    Peticiones:
      POST /absencerequest/{id}/approve  reason    aprobar, comentario opcional
      POST /absencerequest/{id}/reject   reason    rechazar, motivo obligatorio
--%>
<t:layout titleKey="absences.title">
    <c:if test="${not empty mensajeOk}">
        <t:alert tipo="ok" mensaje="${mensajeOk}" toast="true"/>
    </c:if>

    <c:if test="${not empty errorKey}">
        <spring:message code="${errorKey}" var="mensajeError"/>
        <t:alert tipo="error" mensaje="${mensajeError}"/>
    </c:if>

    <div class="page-header">
        <h1>
            <spring:message code="absences.title"/>
            <c:if test="${not empty pending}">
                <span class="chip chip--primary"><spring:message code="absences.counter" arguments="${pending.size()}"/></span>
            </c:if>
        </h1>
    </div>
    <p class="page-header__subtitle"><spring:message code="absences.help"/></p>

    <spring:message code="absences.reason.placeholder" var="txtPlaceholder"/>
    <spring:message code="absences.comment.placeholder" var="txtCommentPlaceholder"/>

    <div class="table-card">
        <c:choose>
            <c:when test="${empty pending}">
                <p class="empty-state">
                    <i class="fa-regular fa-circle-check empty-state__icon" aria-hidden="true"></i>
                    <spring:message code="absences.empty"/>
                </p>
            </c:when>
            <c:otherwise>
                <table class="data-table">
                    <thead>
                        <tr>
                            <th><spring:message code="absences.employee"/></th>
                            <th><spring:message code="absencerequest.type"/></th>
                            <th><spring:message code="absencerequest.list.dates"/></th>
                            <th class="col-number"><spring:message code="absencerequest.list.days"/></th>
                            <th class="col-actions"><span class="visually-hidden"><spring:message code="absencerequest.list.actions"/></span></th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:forEach var="p" items="${pending}">
                            <c:set var="r" value="${p.request()}"/>
                            <tr>
                                <td>
                                    <span class="cell-primary"><c:out value="${p.employee().name()} ${p.employee().surname()}"/></span>
                                    <span class="cell-secondary">
                                        <c:choose>
                                            <c:when test="${empty p.teamName()}"><spring:message code="absences.noTeam"/></c:when>
                                            <c:otherwise><c:out value="${p.teamName()}"/></c:otherwise>
                                        </c:choose>
                                    </span>
                                </td>
                                <td>
                                    <span class="chip ${r.type() == 'VACATION' ? 'chip--primary' : ''}">
                                        <spring:message code="absence.type.${r.type()}"/>
                                    </span>
                                </td>
                                <td>
                                    <span class="cell-primary nowrap"><t:date-range start="${r.startDate()}" end="${r.endDate()}"/></span>
                                    <c:if test="${not empty r.createdAt()}">
                                        <span class="cell-secondary">
                                            <spring:message code="absences.requestedOn"/> <t:date-label value="${r.createdAt().toLocalDate()}"/>
                                        </span>
                                    </c:if>
                                </td>
                                <td class="col-number">${r.days()}</td>
                                <td class="col-actions">
                                    <button type="button" class="btn btn-sm btn-primary" data-toggle-row
                                            data-toggle-group="resolve-${r.id()}"
                                            aria-expanded="false" aria-controls="approve-${r.id()}">
                                        <i class="fa-solid fa-check" aria-hidden="true"></i>
                                        <spring:message code="absences.approve"/>
                                    </button>
                                    <button type="button" class="btn btn-sm btn-danger" data-toggle-row
                                            data-toggle-group="resolve-${r.id()}"
                                            aria-expanded="false" aria-controls="reject-${r.id()}">
                                        <i class="fa-solid fa-xmark" aria-hidden="true"></i>
                                        <spring:message code="absences.reject"/>
                                    </button>
                                </td>
                            </tr>
                            <tr id="approve-${r.id()}" class="detail-row" hidden>
                                <td colspan="5">
                                    <form method="post" action="<c:url value='/absencerequest/${r.id()}/approve'/>"
                                          class="detail-panel detail-panel--success resolve-form">
                                        <label class="form-field">
                                            <spring:message code="absences.comment"/>
                                            <textarea name="reason" rows="2" maxlength="500"
                                                      placeholder="${txtCommentPlaceholder}"></textarea>
                                        </label>
                                        <button type="submit" class="btn btn-primary">
                                            <spring:message code="absences.confirmApprove"/>
                                        </button>
                                    </form>
                                </td>
                            </tr>
                            <tr id="reject-${r.id()}" class="detail-row" hidden>
                                <td colspan="5">
                                    <form method="post" action="<c:url value='/absencerequest/${r.id()}/reject'/>"
                                          class="detail-panel detail-panel--danger resolve-form">
                                        <label class="form-field">
                                            <spring:message code="absences.reason"/>
                                            <textarea name="reason" rows="2" maxlength="500" required
                                                      placeholder="${txtPlaceholder}"></textarea>
                                        </label>
                                        <button type="submit" class="btn btn-danger">
                                            <spring:message code="absences.confirmReject"/>
                                        </button>
                                    </form>
                                </td>
                            </tr>
                        </c:forEach>
                    </tbody>
                </table>
            </c:otherwise>
        </c:choose>
    </div>

    <script src="<c:url value='/resources/scripts/expandable-rows.js'/>"></script>
</t:layout>
