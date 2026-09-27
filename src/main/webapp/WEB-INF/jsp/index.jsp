<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<!DOCTYPE html>
<html lang="${pageContext.response.locale.language}">
<head>
	<meta charset="UTF-8">
	<title><spring:message code="app.titulo"/></title>
	<link rel="stylesheet" href="<c:url value='/resources/css/estilos.css'/>">
</head>
<body>
<h1><spring:message code="app.titulo"/></h1>
</body>
</html>