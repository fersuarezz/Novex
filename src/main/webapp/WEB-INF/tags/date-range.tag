<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true"
        import="java.time.format.DateTimeFormatter" %>
<%@ attribute name="start" required="true" type="java.time.LocalDate" %>
<%@ attribute name="end" required="true" type="java.time.LocalDate" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%-- Rango de fechas que solo repite mes y año si cambian, p. ej. "12 – 15 oct 2026" o "28 sept – 3 oct 2026";
     si empieza y acaba el mismo día se muestra una sola fecha --%>
<c:set var="locale" value="${pageContext.response.locale}"/>
<c:choose>
    <c:when test="${start == end}"><t:date-label value="${start}"/></c:when>
    <c:when test="${start.year != end.year}"><t:date-label value="${start}"/> &ndash; <t:date-label value="${end}"/></c:when>
    <c:when test="${start.month != end.month}">${DateTimeFormatter.ofPattern('d MMM', locale).format(start)} &ndash; <t:date-label value="${end}"/></c:when>
    <c:otherwise>${start.dayOfMonth} &ndash; <t:date-label value="${end}"/></c:otherwise>
</c:choose>
