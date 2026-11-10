<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<t:layout titleKey="ticket.new.titulo">
    <div class="page-header">
        <h1><spring:message code="ticket.new.titulo"/></h1>
    </div>

    <spring:hasBindErrors name="dto">
        <c:forEach var="err" items="${errors.allErrors}">
            <spring:message message="${err}" var="errMsg"/>
            <t:alert tipo="error" mensaje="${errMsg}"/>
        </c:forEach>
    </spring:hasBindErrors>

    <form method="post" action="<c:url value='/tickets/new'/>" class="ticket-form">
        <div class="form-field">
            <label for="type"><spring:message code="ticket.type"/></label>
            <select id="type" name="type" required>
                <option value=""><spring:message code="ticket.select"/></option>
                <c:forEach var="tp" items="${ticketTypes}">
                    <option value="${tp}" ${dto.type() == tp ? 'selected' : ''}>
                        <spring:message code="ticket.type.${tp}"/>
                    </option>
                </c:forEach>
            </select>
        </div>

        <div class="form-field">
            <label for="facilityId"><spring:message code="ticket.facility"/></label>
            <select id="facilityId" name="facilityId" required>
                <option value=""><spring:message code="ticket.select"/></option>
                <c:forEach var="f" items="${facilities}">
                    <option value="${f.id()}" ${dto.facilityId() == f.id() ? 'selected' : ''}>
                        <c:out value="${f.name()}"/>
                    </option>
                </c:forEach>
            </select>
        </div>

        <div class="form-field">
            <label for="description"><spring:message code="ticket.description"/></label>
            <textarea id="description" name="description" rows="5" required><c:out value="${dto.description()}"/></textarea>
        </div>

        <div class="actions actions--right">
            <a class="btn" href="<c:url value='/tickets'/>"><spring:message code="ticket.cancel"/></a>
            <button type="submit" class="btn btn-primary"><spring:message code="ticket.create"/></button>
        </div>
    </form>
</t:layout>
