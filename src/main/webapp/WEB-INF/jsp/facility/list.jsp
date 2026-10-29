<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<t:layout titleKey="facility.list.title">
    <c:if test="${not empty mensajeOk}">
        <t:alert tipo="ok" mensaje="${mensajeOk}" toast="true"/>
    </c:if>

    <div class="page-header">
        <h1><spring:message code="facility.list.title"/></h1>
    </div>

    <div class="toolbar">
        <nav class="tabs" aria-label="<spring:message code='facility.list.filter'/>">
            <a class="tab ${empty selectedType ? 'tab-active' : ''}"
               ${empty selectedType ? 'aria-current="page"' : ''}
               href="<c:url value='/facilities'/>">
                <spring:message code="facility.list.filter.all"/></a>
            <c:forEach var="tipo" items="${types}">
                <a class="tab ${selectedType == tipo.name() ? 'tab-active' : ''}"
                   ${selectedType == tipo.name() ? 'aria-current="page"' : ''}
                   href="<c:url value='/facilities'><c:param name='type' value='${tipo.name()}'/></c:url>">
                    <spring:message code="facility.list.filter.${tipo.name()}" text="${tipo.name()}"/></a>
            </c:forEach>
        </nav>
    </div>

    <%-- Los clientes solo consultan las instalaciones: no miden ni ven el historial de mediciones --%>
    <c:set var="staff" value="${currentRoles.contains('ADMIN') or currentRoles.contains('EMPLOYEE')}"/>
    <spring:message code="facility.list.measure" var="txtMeasure"/>
    <spring:message code="facility.list.history" var="txtHistory"/>

    <div class="table-card">
        <c:choose>
            <c:when test="${empty facilities}">
                <p class="empty-state"><spring:message code="facility.list.empty"/></p>
            </c:when>
            <c:otherwise>
                <table class="data-table">
                    <thead>
                        <tr>
                            <th><spring:message code="facility.list.name"/></th>
                            <th><spring:message code="facility.list.type"/></th>
                            <c:if test="${staff}">
                                <th class="col-actions"><spring:message code="facility.list.actions"/></th>
                            </c:if>
                        </tr>
                    </thead>
                    <tbody>
                        <c:forEach var="facility" items="${facilities}">
                            <tr>
                                <td>
                                    <a class="cell-primary row-link" href="<c:url value='/facilities/${facility.id()}'/>">
                                        <c:out value="${facility.name()}"/></a>
                                </td>
                                <td>
                                    <span class="chip ${facility.isPool() ? 'chip--primary' : ''}">
                                        <spring:message code="facility.${facility.type().name()}" text="${facility.type().name()}"/>
                                    </span>
                                </td>
                                <c:if test="${staff}">
                                    <td class="col-actions">
                                        <c:if test="${facility.isPool()}">
                                            <a class="btn-icon" href="<c:url value='/facilities/${facility.id()}/measurements'/>"
                                               aria-label="${txtHistory}" title="${txtHistory}">
                                                <i class="fa-solid fa-clock-rotate-left" aria-hidden="true"></i>
                                            </a>
                                            <c:if test="${measurablePoolIds.contains(facility.id())}">
                                                <button type="button" class="btn-icon" data-measure
                                                        data-facility-id="${facility.id()}"
                                                        data-facility-name="<c:out value='${facility.name()}'/>"
                                                        aria-label="${txtMeasure}" title="${txtMeasure}">
                                                    <i class="fa-solid fa-flask" aria-hidden="true"></i>
                                                </button>
                                            </c:if>
                                        </c:if>
                                    </td>
                                </c:if>
                            </tr>
                        </c:forEach>
                    </tbody>
                </table>
            </c:otherwise>
        </c:choose>
    </div>

    <dialog id="measurement-modal" class="modal" aria-labelledby="measurement-modal-title"
            data-url="<c:url value='/api/facilities'/>"
            data-error-msg="<spring:message code='measurement.form.error'/>">
        <form method="dialog" class="modal-form">
            <header class="modal-header">
                <h2 id="measurement-modal-title"><spring:message code="measurement.form.title"/></h2>
                <p class="muted" data-facility-label></p>
            </header>

            <label class="form-field">
                <spring:message code="measurement.ph"/>
                <input type="number" name="ph" step="0.01" min="0" max="14" required/>
            </label>
            <label class="form-field">
                <spring:message code="measurement.freeChlorine"/>
                <input type="number" name="freeChlorine" step="0.01" min="0" max="999.99" required/>
            </label>
            <label class="form-field">
                <spring:message code="measurement.alcalinity"/>
                <input type="number" name="alcalinity" step="0.01" min="0" max="9999.99" required/>
            </label>
            <label class="form-field">
                <spring:message code="measurement.cyanuricAcid"/>
                <input type="number" name="cyanuricAcid" step="0.01" min="0" max="9999.99" required/>
            </label>
            <label class="form-field">
                <spring:message code="measurement.calciumHardness"/>
                <input type="number" name="calciumHardness" step="0.01" min="0" max="9999.99" required/>
            </label>

            <p class="alert error" data-modal-error hidden></p>

            <div class="actions actions--between">
                <button type="button" class="btn" data-modal-close><spring:message code="common.cancel"/></button>
                <button type="submit" class="btn btn-primary"><spring:message code="measurement.form.submit"/></button>
            </div>
        </form>
    </dialog>

    <c:if test="${staff}">
        <script src="<c:url value='/resources/scripts/facility/measurement-modal.js'/>"></script>
    </c:if>
</t:layout>
