<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="point" required="true" type="giis.ips.domain.model.dashboard.ChartPointDto" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%-- Etiqueta de un punto: traducida si tiene clave (con su texto de reserva) o literal si es un dato --%>
<c:choose>
    <c:when test="${empty point.labelKey()}"><c:out value="${point.labelText()}"/></c:when>
    <c:otherwise><spring:message code="${point.labelKey()}" text="${point.labelText()}" htmlEscape="true"/></c:otherwise>
</c:choose>
