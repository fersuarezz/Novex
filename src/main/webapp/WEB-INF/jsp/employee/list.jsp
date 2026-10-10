<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<t:layout titleKey="employee.list.title">
    <c:if test="${not empty mensajeOk}">
        <t:alert tipo="ok" mensaje="${mensajeOk}" toast="true"/>
    </c:if>

    <c:if test="${not empty errorKey}">
        <spring:message code="${errorKey}" var="mensajeError"/>
        <t:alert tipo="error" mensaje="${mensajeError}"/>
    </c:if>

    <div class="actions actions--between">
        <h1><spring:message code="employee.list.title"/></h1>
        <div class="display-flex align-center justify-center">
            <a class="btn btn-primary" href="<c:url value='/employees/new'/>"><spring:message code="employee.list.new"/></a>
        </div>
    </div>

    <spring:message code="employee.list.delete.confirm" var="confirmDelete" javaScriptEscape="true"/>

    <c:choose>
        <c:when test="${empty employees}">
            <p class="muted"><spring:message code="employee.list.empty"/></p>
        </c:when>
        <c:otherwise>
            <table>
                <thead>
                    <tr>
                        <th><spring:message code="employee.form.name"/></th>
                        <th><spring:message code="employee.form.nif"/></th>
                        <th><spring:message code="employee.form.email"/></th>
                        <th><spring:message code="employee.form.workday"/></th>
                        <th><spring:message code="employee.list.contract"/></th>
                        <th><spring:message code="employee.list.actions"/></th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="employee" items="${employees}">
                        <tr>
                            <td><c:out value="${employee.name()} ${employee.surname()}"/></td>
                            <td><c:out value="${employee.nif()}"/></td>
                            <td><c:out value="${employee.email()}"/></td>
                            <td>
                                <c:choose>
                                    <c:when test="${empty employee.workday()}">
                                        <span class="muted"><spring:message code="employee.list.noWorkday"/></span>
                                    </c:when>
                                    <c:otherwise>
                                        <spring:message code="workday.${employee.workday().type()}"/>
                                        <br/>
                                        <span class="muted">
                                            ${employee.workday().startHour()}
                                            <c:forEach var="dia" items="${employee.workday().activeDays()}">
                                                <spring:message code="day.short.${dia}"/>
                                            </c:forEach>
                                        </span>
                                    </c:otherwise>
                                </c:choose>
                            </td>
                            <td>
                                <c:if test="${not empty employee.workday()}">
                                    ${employee.workday().contractStartDate()} – ${employee.workday().contractEndDate()}
                                </c:if>
                            </td>
                            <td>
                                <form method="post" action="<c:url value='/employees/${employee.id()}/delete'/>"
                                      onsubmit="return confirm('${confirmDelete}')">
                                    <button type="submit" class="btn btn-danger">
                                        <spring:message code="employee.list.delete"/>
                                    </button>
                                </form>
                            </td>
                        </tr>
                    </c:forEach>
                </tbody>
            </table>
        </c:otherwise>
    </c:choose>
</t:layout>
