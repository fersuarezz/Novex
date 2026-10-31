<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true"
        import="java.time.format.DateTimeFormatter" %>
<%@ attribute name="value" required="true" type="java.time.temporal.TemporalAccessor" %>
<%-- Fecha en el idioma de la página, p. ej. "12 oct 2026" --%>
${DateTimeFormatter.ofPattern('d MMM yyyy', pageContext.response.locale).format(value)}
