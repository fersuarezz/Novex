<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="value" required="false" type="java.math.BigDecimal" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%-- Horas con un decimal en el idioma de la página, p. ej. "12,5 h"; una raya si no hay dato --%>
<c:choose>
    <c:when test="${empty value}"><span class="audit-none" title="<spring:message code='audit.summary.noData'/>">&mdash;</span></c:when>
    <c:otherwise>${String.format(pageContext.response.locale, "%,.1f h", value)}</c:otherwise>
</c:choose>
