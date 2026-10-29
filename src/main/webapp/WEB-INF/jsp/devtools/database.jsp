<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<%--
    Herramientas de desarrollo: base de datos. Reinicia los datos o carga los iniciales.

    Peticiones (devtools.js, a la API):
      POST /api/dev-tools/reset   reiniciar la base de datos en blanco
      POST /api/dev-tools/load    cargar los datos iniciales
--%>
<t:layout titleKey="devtools.database.title">
    <div class="page-header">
        <h1><spring:message code="devtools.database.title"/></h1>
    </div>

    <div class="devtools-cards" data-error-msg="<spring:message code='error.unexpected' htmlEscape='true'/>">
        <section class="form-card" aria-labelledby="reset-title">
            <h2 id="reset-title" class="form-card__title">
                <i class="fa-solid fa-eraser" aria-hidden="true"></i>
                <spring:message code="devtools.reset.title"/>
            </h2>
            <p class="form-card__help"><spring:message code="devtools.reset.help"/></p>
            <form class="api-form" method="post" action="<c:url value='/api/dev-tools/reset'/>">
                <div class="actions actions--right">
                    <button type="submit" class="btn btn-danger"><spring:message code="devtools.reset"/></button>
                </div>
            </form>
        </section>

        <section class="form-card" aria-labelledby="load-title">
            <h2 id="load-title" class="form-card__title">
                <i class="fa-solid fa-database" aria-hidden="true"></i>
                <spring:message code="devtools.load.title"/>
            </h2>
            <p class="form-card__help"><spring:message code="devtools.load.help"/></p>
            <form class="api-form" method="post" action="<c:url value='/api/dev-tools/load'/>">
                <div class="actions actions--right">
                    <button type="submit" class="btn btn-primary"><spring:message code="devtools.load"/></button>
                </div>
            </form>
        </section>

        <div class="actions actions--right">
            <a class="btn btn-primary" href="<c:url value='/home'/>">
                <spring:message code="devtools.goHome"/> <i class="fa-solid fa-arrow-right" aria-hidden="true"></i>
            </a>
        </div>
    </div>

    <script src="<c:url value='/resources/scripts/devTools/devtools.js'/>"></script>
</t:layout>
