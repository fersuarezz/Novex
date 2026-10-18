<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true"
        import="java.time.format.DateTimeFormatter" %>
<%@ attribute name="value" required="true" type="java.time.temporal.TemporalAccessor" %>
<%-- Fecha en formato dd-MM-yyyy, p. ej. "12-10-2026" --%>
${DateTimeFormatter.ofPattern("dd-MM-yyyy").format(value)}
