<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="e" tagdir="/WEB-INF/tags/employee" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<t:layout titleKey="employee.list.title">
    <c:if test="${not empty mensajeOk}">
        <t:alert tipo="ok" mensaje="${mensajeOk}" toast="true"/>
    </c:if>

    <div class="page-header">
        <h1><spring:message code="employee.list.title"/></h1>
        <button type="button" class="btn btn-primary" data-modal-open="employee-modal">
            <spring:message code="employee.list.new"/>
        </button>
    </div>

    <spring:message code="employee.list.delete" var="txtDelete"/>
    <spring:message code="employee.list.details" var="txtDetails"/>

    <div class="table-card"
         data-confirm-msg="<spring:message code='employee.list.delete.confirm' htmlEscape='true'/>"
         data-empty-msg="<spring:message code='employee.list.empty' htmlEscape='true'/>"
         data-error-msg="<spring:message code='error.unexpected' htmlEscape='true'/>">
        <c:choose>
            <c:when test="${empty employees}">
                <p class="empty-state"><spring:message code="employee.list.empty"/></p>
            </c:when>
            <c:otherwise>
                <table class="data-table">
                    <thead>
                        <tr>
                            <th><spring:message code="employee.form.name"/></th>
                            <th><spring:message code="employee.form.nif"/></th>
                            <th class="col-actions"><spring:message code="employee.list.actions"/></th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:forEach var="employee" items="${employees}">
                            <c:set var="workday" value="${employee.workday()}"/>
                            <tr>
                                <td>
                                    <span class="cell-primary"><c:out value="${employee.name()} ${employee.surname()}"/></span>
                                    <span class="cell-secondary"><c:out value="${employee.email()}"/></span>
                                </td>
                                <td class="nowrap"><c:out value="${employee.nif()}"/></td>
                                <td class="col-actions">
                                    <button type="button" class="btn-icon btn-icon--danger"
                                            data-deactivate-url="<c:url value='/api/employees/${employee.id()}/deactivate'/>"
                                            aria-label="${txtDelete}" title="${txtDelete}">
                                        <i class="fa-solid fa-trash" aria-hidden="true"></i>
                                    </button>
                                    <button type="button" class="btn-icon" data-toggle-row
                                            aria-expanded="false" aria-controls="detail-${employee.id()}"
                                            aria-label="${txtDetails}" title="${txtDetails}">
                                        <i class="fa-solid fa-chevron-down" aria-hidden="true"></i>
                                    </button>
                                </td>
                            </tr>
                            <tr id="detail-${employee.id()}" class="detail-row" hidden>
                                <td colspan="3">
                                    <div class="detail-panel">
                                    <c:choose>
                                        <c:when test="${empty workday}">
                                            <span class="muted"><spring:message code="workday.none"/></span>
                                        </c:when>
                                        <c:otherwise>
                                            <div class="detail-grid">
                                                <div>
                                                    <span class="detail-label"><spring:message code="employee.form.workday"/></span>
                                                    <span class="detail-value">
                                                        <span class="chip ${workday.type() == 'FULL_TIME' ? 'chip--primary' : ''}">
                                                            <spring:message code="workday.${workday.type()}"/>
                                                        </span>
                                                    </span>
                                                </div>
                                                <div>
                                                    <span class="detail-label"><spring:message code="employee.form.startTime"/></span>
                                                    <span class="detail-value">${workday.startHour()}</span>
                                                </div>
                                                <div>
                                                    <span class="detail-label"><spring:message code="employee.form.daysOfWork"/></span>
                                                    <div class="chip-group">
                                                        <c:forEach var="dia" items="${dias}">
                                                            <spring:message code="day.${dia}" var="nombreDia"/>
                                                            <span class="chip chip--day ${workday.activeDays().contains(dia) ? 'chip--active' : ''}"
                                                                  title="${nombreDia}"><spring:message code="day.short.${dia}"/></span>
                                                        </c:forEach>
                                                    </div>
                                                </div>
                                                <div>
                                                    <span class="detail-label"><spring:message code="employee.form.contractStartDate"/></span>
                                                    <span class="detail-value">${workday.contractStartDate()}</span>
                                                </div>
                                                <div>
                                                    <span class="detail-label"><spring:message code="employee.form.contractEndDate"/></span>
                                                    <span class="detail-value">${workday.contractEndDate()}</span>
                                                </div>
                                            </div>
                                        </c:otherwise>
                                    </c:choose>
                                    </div>
                                </td>
                            </tr>
                        </c:forEach>
                    </tbody>
                </table>
            </c:otherwise>
        </c:choose>
    </div>

    <t:modal id="confirm-modal" titleKey="modal.confirm.title">
        <jsp:attribute name="actions">
            <button type="submit" class="btn" value="cancel" autofocus><spring:message code="common.cancel"/></button>
            <button type="submit" class="btn btn-danger" value="accept"><spring:message code="common.confirm"/></button>
        </jsp:attribute>
        <jsp:body>
            <p data-modal-message></p>
        </jsp:body>
    </t:modal>

    <c:url var="createUrl" value="/api/employees"/>
    <t:modal id="employee-modal" titleKey="employee.form.title" styleClass="modal--wide">
        <jsp:attribute name="actions">
            <button type="button" class="btn" data-modal-close>
                <spring:message code="common.cancel"/>
            </button>
            <button type="submit" form="employee-form" class="btn btn-primary">
                <spring:message code="employee.form.submit"/>
            </button>
        </jsp:attribute>
        <jsp:body>
            <div class="alert error" data-form-error hidden
                 data-default-msg="<spring:message code='error.unexpected' htmlEscape='true'/>"></div>
            <e:employee-form id="employee-form" action="${createUrl}"/>
        </jsp:body>
    </t:modal>

    <script src="<c:url value='/resources/scripts/modal.js'/>"></script>
    <script src="<c:url value='/resources/scripts/expandable-rows.js'/>"></script>
    <script src="<c:url value='/resources/scripts/employees/list.js'/>"></script>
    <script src="<c:url value='/resources/scripts/employees/create.js'/>"></script>
</t:layout>
