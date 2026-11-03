<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true"
        import="java.time.format.DateTimeFormatter" %>
<%@ attribute name="value" required="true" type="java.time.LocalDateTime" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%-- Fecha con día de la semana y hora en el idioma de la página, p. ej. "lunes, 12 oct 2026 a las 09:00" --%>
<spring:message code="common.dateAtTime"
                arguments="${DateTimeFormatter.ofPattern('EEEE, d MMM yyyy', pageContext.response.locale).format(value)};${DateTimeFormatter.ofPattern('HH:mm').format(value)}"
                argumentSeparator=";"/>
