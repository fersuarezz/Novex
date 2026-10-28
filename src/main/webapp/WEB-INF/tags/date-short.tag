<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true"
        import="java.time.format.DateTimeFormatter" %>
<%@ attribute name="value" required="true" type="java.time.temporal.TemporalAccessor" %>
<%@ attribute name="withYear" required="false" type="java.lang.Boolean" %>
<%-- Fecha corta según el idioma de la página, p. ej. "1 sep" o, con año, "1 sep 2026" --%>
${DateTimeFormatter.ofPattern(withYear ? 'd MMM yyyy' : 'd MMM', pageContext.response.locale).format(value)}
