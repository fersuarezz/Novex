<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true"
        import="java.time.format.DateTimeFormatter" %>
<%@ attribute name="value" required="true" type="java.time.LocalDateTime" %>
<%-- Fecha y hora con segundos, compacta para una tabla, p. ej. "11/11/2026 13:05:42", con la hora en gris. La fecha completa va en el título --%>
<time datetime="${value}" title="${DateTimeFormatter.ofPattern('EEEE, d MMMM yyyy HH:mm:ss', pageContext.response.locale).format(value)}">${DateTimeFormatter.ofPattern('dd/MM/yyyy').format(value)} <span class="audit-time">${DateTimeFormatter.ofPattern('HH:mm:ss').format(value)}</span></time>
