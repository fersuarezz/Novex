<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<t:layout titleKey="employee.form.title">
    <h1><spring:message code="employee.form.title"/></h1>

    <c:if test="${not empty errorKey}">
        <spring:message code="${errorKey}" var="mensajeError"/>
        <t:alert tipo="error" mensaje="${mensajeError}"/>
    </c:if>

    <c:if test="${empty employees}">
        <t:alert tipo="info" mensaje="<spring:message code='employee.list.empty'/>"/>
    </c:if>

    <table test="${not empty employees}" class="table table-striped">
        <thead>
            <tr>
                <th><spring:message code="employee.list.name"/></th>
                <th><spring:message code="employee.list.position"/></th>
                <th><spring:message code="employee.list.department"/></th>
                <th><spring:message code="employee.list.actions"/></th>
            </tr>
        </thead>
        <tbody>
            <c:forEach var="employee" items="${employees}">
                <tr>
                    <td>${employee.name}</td>
                    <td>${employee.position}</td>
                    <td>${employee.department}</td>
                    <td>
                        <a href="<c:url value='/employees/edit/${employee.id}'/>" class="btn btn-primary">
                            <spring:message code="employee.list.edit"/>
                        </a>
                        <a href="<c:url value='/employees/delete/${employee.id}'/>" class="btn btn-danger">
                            <spring:message code="employee.list.delete"/>
                        </a>
                    </td>
                </tr>
            </c:forEach>
        </tbody>

    </table>
</t:layout>
