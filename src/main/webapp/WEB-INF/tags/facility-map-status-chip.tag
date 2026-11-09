<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="value" required="true" %>
<%@ attribute name="labelKey" required="true" %>
<%@ attribute name="checked" required="true" type="java.lang.Boolean" %>
<%-- Chip de radio del filtro de estado del mapa (campo "status").
     Con value vacío es la opción "Todos" y no lleva punto de color.
     El color de cada estado lo pone components.css según la clase map-status--ESTADO. --%>

<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<label class="status-chip status-chip--${value} map-status--${value}">
    <input type="radio" name="status" value="${value}" ${checked ? 'checked' : ''}>
    <span>
        <c:if test="${not empty value}">
            <span class="status-chip__dot" aria-hidden="true"></span>
        </c:if>
        <spring:message code="${labelKey}" text="${value}"/>
    </span>
</label>
