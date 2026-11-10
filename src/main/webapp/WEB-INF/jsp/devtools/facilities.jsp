<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<%--
    Herramientas de desarrollo: instalaciones. Da de alta lo que la aplicación no gestiona.

    Modelo esperado:
      types      List<FacilityTypeDto>  tipos de instalación existentes
      bookTypes  BookType[]             tipos de reserva posibles (individual, colectiva o ninguna)

    Peticiones (devtools.js, a la API):
      POST /api/dev-tools/facility-types   crear un tipo de instalación
      POST /api/dev-tools/facilities       crear una instalación
--%>
<t:layout titleKey="devtools.facilities.title">
    <div class="page-header">
        <h1><spring:message code="devtools.facilities.title"/></h1>
    </div>

    <div class="devtools-cards" data-error-msg="<spring:message code='error.unexpected' htmlEscape='true'/>">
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
                                <option value="${bookType}"><spring:message code="bookType.${bookType}"/></option>
                            </c:forEach>
                        </select>
                    </label>
                    <label class="form-field form-field--full form-check">
                        <input type="checkbox" name="allowsConcurrentCourses">
                        <span><spring:message code="devtools.facilityType.concurrent"/></span>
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
                        <select name="type" required data-book-type-select>
                            <option value="" disabled selected><spring:message code="devtools.facility.chooseType"/></option>
                            <c:forEach var="tipo" items="${types}">
                                <option value="${tipo.name()}" data-book-type="${tipo.bookType()}">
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
                    <%-- El aforo mínimo es de la instalación y solo se pide si su tipo es de uso colectivo --%>
                    <label class="form-field" data-collective-only hidden>
                        <spring:message code="devtools.facility.minCapacity"/>
                        <input type="number" name="minCapacity" min="2" step="1">
                    </label>
                    <p class="form-field--full muted" data-collective-only hidden><spring:message code="devtools.facility.minCapacityHint"/></p>
                </div>
                <div class="actions actions--right">
                    <button type="submit" class="btn btn-primary"><spring:message code="devtools.create"/></button>
                </div>
            </form>
        </section>
    </div>

    <script src="<c:url value='/resources/scripts/devTools/devtools.js'/>"></script>
</t:layout>
