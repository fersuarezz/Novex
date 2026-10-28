<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<%--
    Herramientas de desarrollo: reiniciar los datos y dar de alta lo que la aplicación no gestiona.

    Modelo esperado:
      types      List<FacilityTypeDto>  tipos de instalación existentes
      bookTypes  BookType[]             formas de reserva posibles de un tipo

    Peticiones (devtools.js, a la API):
      POST /api/dev-tools/reset            reiniciar la base de datos en blanco
      POST /api/dev-tools/load             cargar los datos iniciales
      POST /api/dev-tools/facility-types   crear un tipo de instalación
      POST /api/dev-tools/facilities       crear una instalación
--%>
<t:layout titleKey="devtools.title">
    <div class="page-header">
        <h1><spring:message code="devtools.title"/></h1>
    </div>

    <div class="actions" data-error-msg="<spring:message code='error.unexpected' htmlEscape='true'/>">
        <form class="api-form" method="post" action="<c:url value='/api/dev-tools/reset'/>">
            <button type="submit" class="btn">
                <spring:message code="devtools.reset"/>
            </button>
        </form>

        <form class="api-form" method="post" action="<c:url value='/api/dev-tools/load'/>">
            <button type="submit" class="btn btn-primary">
                <spring:message code="devtools.load"/>
            </button>
        </form>
    </div>

    <section class="form-card" aria-labelledby="facility-type-title">
        <h2 id="facility-type-title" class="form-card__title">
            <i class="fa-solid fa-shapes" aria-hidden="true"></i>
            <spring:message code="devtools.facilityType.title"/>
        </h2>
        <form class="json-form" method="post" action="<c:url value='/api/dev-tools/facility-types'/>" data-reload>
            <div class="form-grid">
                <label class="form-field">
                    <spring:message code="devtools.facilityType.name"/>
                    <input type="text" name="name" maxlength="50" required autocomplete="off">
                </label>
                <label class="form-field">
                    <spring:message code="devtools.facilityType.bookType"/>
                    <select name="bookType" required>
                        <c:forEach var="bookType" items="${bookTypes}">
                            <option value="${bookType}">${bookType}</option>
                        </c:forEach>
                    </select>
                </label>
                <label class="form-field form-field--full">
                    <span>
                        <input type="checkbox" name="allowsConcurrentCourses">
                        <spring:message code="devtools.facilityType.concurrent"/>
                    </span>
                </label>
            </div>
            <div class="actions actions--right">
                <button type="submit" class="btn btn-primary"><spring:message code="devtools.create"/></button>
            </div>
        </form>
    </section>

    <section class="form-card" aria-labelledby="facility-title">
        <h2 id="facility-title" class="form-card__title">
            <i class="fa-solid fa-building" aria-hidden="true"></i>
            <spring:message code="devtools.facility.title"/>
        </h2>
        <form class="json-form" method="post" action="<c:url value='/api/dev-tools/facilities'/>">
            <div class="form-grid">
                <label class="form-field form-field--full">
                    <spring:message code="devtools.facility.name"/>
                    <input type="text" name="name" maxlength="150" required autocomplete="off">
                </label>
                <label class="form-field">
                    <spring:message code="devtools.facility.type"/>
                    <select name="type" required>
                        <option value="" disabled selected><spring:message code="devtools.facility.chooseType"/></option>
                        <c:forEach var="tipo" items="${types}">
                            <option value="${tipo.name()}">
                                <spring:message code="facility.${tipo.name()}" text="${tipo.name()}"/>
                                &middot;
                                <spring:message code="${tipo.allowsConcurrentCourses() ? 'facility.detail.concurrent' : 'facility.detail.exclusive'}"/>
                            </option>
                        </c:forEach>
                    </select>
                </label>
                <label class="form-field">
                    <spring:message code="devtools.facility.capacity"/>
                    <input type="number" name="capacity" min="1" step="1" required>
                </label>
            </div>
            <div class="actions actions--right">
                <button type="submit" class="btn btn-primary"><spring:message code="devtools.create"/></button>
            </div>
        </form>
    </section>

    <div class="actions actions--right">
        <a class="btn btn-primary" href="<c:url value='/home'/>">
            <spring:message code="devtools.goToApp"/> <i class="fa-solid fa-arrow-right" aria-hidden="true"></i>
        </a>
    </div>

    <script src="<c:url value='/resources/scripts/devTools/devtools.js'/>"></script>
</t:layout>
