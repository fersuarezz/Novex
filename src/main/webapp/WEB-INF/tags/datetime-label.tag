<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true"
        import="java.time.format.DateTimeFormatter, java.time.format.FormatStyle" %>
<%@ attribute name="value" required="true" type="java.time.LocalDateTime" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%-- Fecha larga y hora en el idioma del usuario, p. ej. "Lunes, 12 de octubre de 2026 a las 09:00" --%>
<c:set var="date" value="${value.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(pageContext.response.locale))}"/>
<c:set var="date" value="${fn:toUpperCase(fn:substring(date, 0, 1))}${fn:substring(date, 1, fn:length(date))}"/>
<spring:message code="common.dateAtTime"
                arguments="${date};${DateTimeFormatter.ofPattern('HH:mm').format(value)}"
                argumentSeparator=";"/>
