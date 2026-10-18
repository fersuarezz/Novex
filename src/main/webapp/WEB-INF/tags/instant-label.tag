<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true"
        import="java.time.format.DateTimeFormatter, java.time.format.FormatStyle" %>
<%@ attribute name="value" required="true" type="java.time.LocalDateTime" %>
<%-- Fecha y hora legibles en el idioma del usuario, p. ej. "lunes, 5 de octubre de 2026, 10:00" --%>
${value.format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.FULL, FormatStyle.SHORT).withLocale(pageContext.response.locale))}
