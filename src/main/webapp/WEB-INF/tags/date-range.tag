<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="start" required="true" type="java.time.LocalDate" %>
<%@ attribute name="end" required="true" type="java.time.LocalDate" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%-- Rango de fechas; si empieza y acaba el mismo dia solo se muestra una --%>
<c:choose>
    <c:when test="${start == end}"><t:date-label value="${start}"/></c:when>
    <c:otherwise><t:date-label value="${start}"/> – <t:date-label value="${end}"/></c:otherwise>
</c:choose>
