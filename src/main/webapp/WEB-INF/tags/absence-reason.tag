<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="request" required="true" type="giis.ips.domain.model.absence.AbsenceRequestDto" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%--
    Motivo de resolucion de una solicitud, en una linea con un icono que indica quien lo dio:
    - sin approver: denegacion automatica; el motivo es una clave de mensaje y se traduce.
    - con approver: lo escribio el administrador; se muestra tal cual (escapado).
--%>
<c:set var="reason" value="${request.resolutionReason()}"/>
<c:if test="${not empty reason}">
    <c:choose>
        <c:when test="${empty request.approverId()}">
            <spring:message code="absencerequest.list.autoRejected" var="origen"/>
            <span class="reason" title="${origen}">
                <i class="fa-solid fa-gear" aria-hidden="true"></i>
                <span class="visually-hidden">${origen}:</span>
                <spring:message code="error.${reason}" text="${reason}" htmlEscape="true"/>
            </span>
        </c:when>
        <c:otherwise>
            <spring:message code="absencerequest.list.adminReason" var="origen"/>
            <span class="reason" title="${origen}">
                <i class="fa-solid fa-user-tie" aria-hidden="true"></i>
                <span class="visually-hidden">${origen}:</span>
                <c:out value="${reason}"/>
            </span>
        </c:otherwise>
    </c:choose>
</c:if>
