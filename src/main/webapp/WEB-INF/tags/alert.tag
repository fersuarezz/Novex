<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="tipo" required="true" description="error u ok" %>
<%@ attribute name="mensaje" required="true" %>
<%@ attribute name="toast" required="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<div class="alert ${tipo}${toast ? ' toast' : ''}" role="${tipo == 'error' ? 'alert' : 'status'}"><c:out value="${mensaje}"/></div>