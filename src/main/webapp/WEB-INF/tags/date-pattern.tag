<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true"
        import="java.time.format.DateTimeFormatter" %>
<%@ attribute name="value" required="true" type="java.time.temporal.TemporalAccessor" %>
<%@ attribute name="pattern" required="true" %>
<%-- Fecha con el patrón indicado en el idioma de la página, p. ej. pattern="EEE" da "mié" --%>
${DateTimeFormatter.ofPattern(pattern, pageContext.response.locale).format(value)}
