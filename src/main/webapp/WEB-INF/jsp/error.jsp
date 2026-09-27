<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="es">
<head>
	<meta charset="UTF-8">
	<title>Error</title>
	<link rel="stylesheet" href="<c:url value='/resources/css/estilos.css'/>">
</head>
<body>
	<h1>Error</h1>
	<p class="error"><c:out value="${mensaje}" default="Se ha producido un error"/></p>
	<p><a href="<c:url value='/'/>">Volver al inicio</a></p>
</body>
</html>
