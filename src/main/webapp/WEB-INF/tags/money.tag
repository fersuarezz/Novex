<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="value" required="true" type="java.math.BigDecimal" %>
<%-- Importe en euros con el formato del idioma de la página, p. ej. "1.030,00 €" --%>
${String.format(pageContext.response.locale, "%,.2f €", value)}
