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

    <form method="post" action="<c:url value='/employees/new'/>">
        <label class="form-field">
            <spring:message code="employee.form.nif"/>
            <input type="text" name="nif" value="${employee.nif()}" required pattern="\d{8}[A-Z]"/>
        </label>
        <label class="form-field">
            <spring:message code="employee.form.name"/>
            <input type="text" name="name" value="${employee.name()}" required/>
        </label>
        <label class="form-field">
            <spring:message code="employee.form.surname"/>
            <input type="text" name="surname" value="${employee.surname()}" required/>
        </label>
        <label class="form-field">
            <spring:message code="employee.form.email"/>
            <input type="email" name="email" value="${employee.email()}" required/>
        </label>
        <label class="form-field">
            <spring:message code="employee.form.startTime"/>
            <select name="startTime" required>
                <c:forEach var="hora" items="${horas}">
                    <option value="${hora}" ${employee.startTime() == hora ? 'selected' : ''}>${hora}</option>
                </c:forEach>
            </select>
        </label>

        <fieldset class="form-field">
            <legend><spring:message code="employee.form.daysOfWork"/></legend>
            <div class="form-days">
                <c:forEach var="dia" items="${dias}">
                    <label>
                        <input type="checkbox"
                               name="activeDays"
                               value="${dia}"
                            ${employee.activeDays().contains(dia) ? 'checked' : ''} />
                        <spring:message code="employee.form.day.${dia}"/>
                    </label>
                </c:forEach>
            </div>
        </fieldset>

        <label class="form-field">
            <spring:message code="employee.form.workday"/>
            <select name="workdayType" required>
                <c:forEach var="tipo" items="${tipos}">
                    <option value="${tipo}" ${employee.workdayType() == tipo ? 'selected' : ''}>
                        <spring:message code="employee.form.workday.${tipo}"/>
                    </option>
                </c:forEach>
            </select>
        </label>

        <label class="form-field">
            <spring:message code="employee.form.contractStartDate"/>
            <input type="date" name="contractStartDate" value="${employee.contractStartDate()}" required/>
        </label>
        <label class="form-field">
            <spring:message code="employee.form.contractEndDate"/>
            <input type="date" name="contractEndDate" value="${employee.contractEndDate()}" required/>
        </label>

        <div class="actions actions--right">
            <button type="submit" class="btn btn-primary"><spring:message code="employee.form.submit"/></button>
        </div>
    </form>
</t:layout>
