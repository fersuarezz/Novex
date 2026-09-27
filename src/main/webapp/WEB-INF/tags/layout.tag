<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>

<%@ attribute name="titleKey" required="true" %>

<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>

<!DOCTYPE html>
<html lang="${pageContext.response.locale.language}">
<head>
    <meta charset="UTF-8">
    <title><spring:message code="${titleKey}"/></title>
    <link rel="stylesheet" href="<c:url value='/resources/css/estilos.css'/>">
</head>
<body>
    <nav>
        <a href="<c:url value='/'/>"><spring:message code="nav.inicio"/></a>
    </nav>
    <main>
        <jsp:doBody/>
    </main>
    <footer>IPS2026-PL41</footer>
</body>
</html>