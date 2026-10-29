<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<%--
    Mapa de instalaciones a pantalla completa (Leaflet), con los filtros en un panel flotante.
    Modelo: items (List<FacilityMapItemDto>), types (List<FacilityTypeDto>), statuses (FacilityStatus[]),
            selectedType (String o null), selectedStatus (FacilityStatus o null), reserved (boolean),
            clubHours (ClubHours)
    Los tres filtros se combinan: cada enlace conserva el valor de los otros dos.
--%>
<t:layout titleKey="map.title" wide="true">
    <%-- Versión de los scripts del mapa: cámbiala al modificarlos para que el navegador no use la caché --%>
    <c:set var="assetVersion" value="6"/>
    <link rel="stylesheet" href="https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/leaflet.min.css"
          referrerpolicy="no-referrer">

    <div class="facility-map">
        <div id="facility-map" class="facility-map__canvas"
             role="region" aria-label="<spring:message code='map.label'/>"></div>

        <%-- Panel flotante: título, horario y filtros --%>
        <section class="facility-map__panel">
            <header class="facility-map__heading">
                <h1><spring:message code="map.title"/></h1>
                <p>
                    <i class="fa-regular fa-clock" aria-hidden="true"></i>
                    <spring:message code="map.schedule" arguments="${clubHours.opening()},${clubHours.closing()}"/>
                </p>
            </header>

            <%-- Filtros: un formulario GET que se envía solo al cambiar cualquier campo (map-filters.js).
                 Las opciones salen del modelo, así que un tipo o un estado nuevo aparece sin tocar esta vista. --%>
            <form class="facility-map__filters" method="get" action="<c:url value='/map'/>" data-auto-submit>
                <label class="facility-map__field">
                    <span class="facility-map__label"><spring:message code="map.filter.type"/></span>
                    <select name="type">
                        <option value=""><spring:message code="facility.list.filter.all"/></option>
                        <c:forEach var="tipo" items="${types}">
                            <option value="${tipo.name()}" ${selectedType == tipo.name() ? 'selected' : ''}>
                                <spring:message code="facility.${tipo.name()}" text="${tipo.name()}"/>
                            </option>
                        </c:forEach>
                    </select>
                </label>

                <fieldset class="facility-map__field">
                    <legend class="facility-map__label"><spring:message code="map.filter.status"/></legend>
                    <div class="facility-map__chips">
                        <label class="status-chip">
                            <input type="radio" name="status" value="" ${empty selectedStatus ? 'checked' : ''}>
                            <span><spring:message code="map.filter.status.all"/></span>
                        </label>
                        <c:forEach var="estado" items="${statuses}">
                            <label class="status-chip" style="--status-color: var(--map-status-${estado}, var(--color-gray-600));">
                                <input type="radio" name="status" value="${estado}" ${selectedStatus == estado ? 'checked' : ''}>
                                <span>
                                    <span class="status-chip__dot" aria-hidden="true"></span>
                                    <spring:message code="map.status.${estado}" text="${estado}"/>
                                </span>
                            </label>
                        </c:forEach>
                    </div>
                </fieldset>

                <label class="facility-map__toggle">
                    <span>
                        <i class="fa-solid fa-bookmark" aria-hidden="true"></i>
                        <spring:message code="map.filter.reserved"/>
                    </span>
                    <input type="checkbox" name="reserved" value="true" role="switch" ${reserved ? 'checked' : ''}>
                </label>

                <noscript>
                    <button type="submit" class="btn btn-sm btn-primary"><spring:message code="map.filter.apply"/></button>
                </noscript>
            </form>

            <c:if test="${empty items}">
                <p class="facility-map__empty"><spring:message code="map.empty"/></p>
            </c:if>
        </section>

        <%-- Leyenda flotante: el color de cada zona indica el estado actual de la instalación --%>
        <ul class="facility-map__legend" aria-label="<spring:message code='map.legend'/>">
            <c:forEach var="estado" items="${statuses}">
                <li style="--status-color: var(--map-status-${estado});">
                    <span class="facility-map__swatch" aria-hidden="true"></span>
                    <spring:message code="map.status.${estado}"/>
                </li>
            </c:forEach>
            <li class="facility-map__legend-reserved">
                <i class="fa-solid fa-bookmark" aria-hidden="true"></i>
                <spring:message code="map.reserved"/>
            </li>
        </ul>
    </div>

    <%-- Datos de cada instalación: no se muestran; map.js los usa para dibujar las zonas y rellenar el diálogo --%>
    <div class="facility-map__data" hidden>
        <c:forEach var="item" items="${items}">
            <t:facility-map-item item="${item}"/>
        </c:forEach>
    </div>

    <%-- Diálogo que se abre al pulsar una instalación en el mapa; map.js lo rellena con su tarjeta --%>
    <t:modal id="facility-modal" titleKey="map.dialog.title">
        <jsp:attribute name="actions">
            <button type="submit" class="btn"><spring:message code="common.close"/></button>
            <a class="btn btn-primary" href="#" data-facility-book>
                <i class="fa-solid fa-calendar-plus" aria-hidden="true"></i>
                <spring:message code="map.dialog.book"/>
            </a>
        </jsp:attribute>
        <jsp:body>
            <div data-facility-detail></div>
        </jsp:body>
    </t:modal>

    <script src="https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/leaflet.min.js"
            referrerpolicy="no-referrer"></script>
    <script src="<c:url value='/resources/scripts/modal.js'/>"></script>
    <script src="<c:url value='/resources/scripts/facility/map-filters.js'><c:param name='v' value='${assetVersion}'/></c:url>"></script>
    <script src="<c:url value='/resources/scripts/facility/map.js'><c:param name='v' value='${assetVersion}'/></c:url>"></script>
</t:layout>
