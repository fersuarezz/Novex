<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="e" tagdir="/WEB-INF/tags/employee" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<t:layout titleKey="employee.list.title">
    <div class="page-header">
        <h1><spring:message code="employee.list.title"/></h1>
        <button type="button" class="btn btn-primary" data-modal-open="employee-modal" data-employee-new>
            <spring:message code="employee.list.new"/>
        </button>
    </div>

    <spring:message code="employee.list.edit" var="txtEdit"/>
    <spring:message code="workday.add" var="txtAddWorkday"/>
    <spring:message code="workday.edit" var="txtEditWorkday"/>
    <spring:message code="workday.delete" var="txtDeleteWorkday"/>
    <spring:message code="employee.list.delete" var="txtDelete"/>
    <spring:message code="employee.list.password" var="txtPassword"/>
    <spring:message code="employee.list.details" var="txtDetails"/>

    <div class="table-card"
         data-confirm-msg="<spring:message code='employee.list.delete.confirm' htmlEscape='true'/>"
         data-password-confirm-msg="<spring:message code='employee.list.password.confirm' htmlEscape='true'/>"
         data-copied-msg="<spring:message code='employee.password.copied' htmlEscape='true'/>"
         data-workday-confirm-msg="<spring:message code='workday.delete.confirm' htmlEscape='true'/>"
         data-workday-empty-msg="<spring:message code='workday.empty' htmlEscape='true'/>"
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
                            <tr>
                                <td>
                                    <span class="cell-primary"><c:out value="${employee.name()} ${employee.surname()}"/></span>
                                    <span class="cell-secondary"><c:out value="${employee.email()}"/></span>
                                </td>
                                <td class="nowrap"><c:out value="${employee.nif()}"/></td>
                                <td class="col-actions">
                                    <button type="button" class="btn-icon"
                                            data-edit-url="<c:url value='/api/employees/${employee.id()}'/>"
                                            aria-label="${txtEdit}" title="${txtEdit}">
                                        <i class="fa-solid fa-pen" aria-hidden="true"></i>
                                    </button>
                                    <button type="button" class="btn-icon"
                                            data-password-url="<c:url value='/api/employees/${employee.id()}/password'/>"
                                            aria-label="${txtPassword}" title="${txtPassword}">
                                        <i class="fa-solid fa-key" aria-hidden="true"></i>
                                    </button>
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
                                    <div class="detail-actions">
                                        <button type="button" class="btn"
                                                data-edit-url="<c:url value='/api/employees/${employee.id()}'/>" data-workday-new>
                                            <i class="fa-solid fa-plus" aria-hidden="true"></i> ${txtAddWorkday}
                                        </button>
                                    </div>
                                    <c:choose>
                                        <c:when test="${empty employee.allWorkdays()}">
                                            <span class="muted"><spring:message code="workday.empty"/></span>
                                        </c:when>
                                        <c:otherwise>
                                            <table class="data-table workday-table">
                                                <thead>
                                                    <tr>
                                                        <th><spring:message code="workday.status"/></th>
                                                        <th><spring:message code="employee.form.workday"/></th>
                                                        <th><spring:message code="employee.form.startTime"/></th>
                                                        <th><spring:message code="employee.form.daysOfWork"/></th>
                                                        <th><spring:message code="employee.form.contractStartDate"/></th>
                                                        <th><spring:message code="employee.form.contractEndDate"/></th>
                                                        <th class="col-actions"></th>
                                                    </tr>
                                                </thead>
                                                <tbody>
                                                    <c:forEach var="w" items="${employee.allWorkdays()}">
                                                        <c:choose>
                                                            <c:when test="${w.isActiveOn(hoy)}"><c:set var="estado" value="current"/></c:when>
                                                            <c:when test="${w.contractEndDate().isBefore(hoy)}"><c:set var="estado" value="past"/></c:when>
                                                            <c:otherwise><c:set var="estado" value="future"/></c:otherwise>
                                                        </c:choose>
                                                        <tr class="${estado == 'past' ? 'is-past' : ''}">
                                                            <td>
                                                                <span class="chip ${estado == 'current' ? 'chip--primary' : ''}">
                                                                    <spring:message code="workday.status.${estado}"/>
                                                                </span>
                                                            </td>
                                                            <td><spring:message code="workday.${w.type()}"/></td>
                                                            <td>${w.startHour()}</td>
                                                            <td>
                                                                <div class="chip-group">
                                                                    <c:forEach var="dia" items="${dias}">
                                                                        <spring:message code="day.${dia}" var="nombreDia"/>
                                                                        <span class="chip chip--day ${w.activeDays().contains(dia) ? 'chip--active' : ''}"
                                                                              title="${nombreDia}"><spring:message code="day.short.${dia}"/></span>
                                                                    </c:forEach>
                                                                </div>
                                                            </td>
                                                            <td class="nowrap"><t:date-label value="${w.contractStartDate()}"/></td>
                                                            <td class="nowrap"><t:date-label value="${w.contractEndDate()}"/></td>
                                                            <td class="col-actions">
                                                                <c:if test="${estado != 'past'}">
                                                                    <button type="button" class="btn-icon"
                                                                            data-edit-url="<c:url value='/api/employees/${employee.id()}'/>"
                                                                            data-workday-id="${w.id()}"
                                                                            aria-label="${txtEditWorkday}" title="${txtEditWorkday}">
                                                                        <i class="fa-solid fa-pen" aria-hidden="true"></i>
                                                                    </button>
                                                                </c:if>
                                                                <c:if test="${estado == 'future'}">
                                                                    <button type="button" class="btn-icon btn-icon--danger"
                                                                            data-workday-delete-url="<c:url value='/api/employees/${employee.id()}/workdays/${w.id()}'/>"
                                                                            aria-label="${txtDeleteWorkday}" title="${txtDeleteWorkday}">
                                                                        <i class="fa-solid fa-trash" aria-hidden="true"></i>
                                                                    </button>
                                                                </c:if>
                                                            </td>
                                                        </tr>
                                                    </c:forEach>
                                                </tbody>
                                            </table>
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

    <t:modal id="password-modal" titleKey="employee.password.title">
        <jsp:attribute name="actions">
            <button type="button" class="btn" data-password-copy>
                <spring:message code="employee.password.copy"/>
            </button>
            <button type="submit" class="btn btn-primary" value="close" autofocus>
                <spring:message code="common.close"/>
            </button>
        </jsp:attribute>
        <jsp:body>
            <p class="muted"><spring:message code="employee.password.help"/></p>
            <p><code class="issued-account__value issued-account__value--password" data-password-value></code></p>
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
            <div data-form-texts
                 data-create-title="<spring:message code='employee.form.title' htmlEscape='true'/>"
                 data-create-submit="<spring:message code='employee.form.submit' htmlEscape='true'/>"
                 data-edit-title="<spring:message code='employee.form.edit.title' htmlEscape='true'/>"
                 data-edit-submit="<spring:message code='employee.form.edit.submit' htmlEscape='true'/>"
                 data-workday-edit-title="<spring:message code='workday.edit' htmlEscape='true'/>"
                 data-workday-add-title="<spring:message code='workday.add' htmlEscape='true'/>">
                <div class="alert error" data-form-error hidden
                     data-default-msg="<spring:message code='error.unexpected' htmlEscape='true'/>"></div>
                <e:employee-form id="employee-form" action="${createUrl}"/>
            </div>
        </jsp:body>
    </t:modal>

    <script src="<c:url value='/resources/scripts/modal.js'/>"></script>
    <script src="<c:url value='/resources/scripts/expandable-rows.js'/>"></script>
    <script src="<c:url value='/resources/scripts/employees/list.js'/>"></script>
    <script src="<c:url value='/resources/scripts/employees/form.js'/>"></script>
</t:layout>
