<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="tipo" required="true" description="error u ok" %>
<%@ attribute name="mensaje" required="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<div class="alert ${tipo}"><c:out value="${mensaje}"/></div>
