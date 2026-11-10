<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="item" required="true" type="giis.ips.domain.model.facility.map.FacilityMapItemDto" %>
<%-- Ficha de una instalación: estado actual, tipo, horario de hoy, cursillos de hoy
     (con su horario y los días en que se imparten) y reservas de hoy que no han terminado, una por franja (las del usuario se marcan como suyas).
     No se muestra en la página: resources/scripts/map/map.js lee los atributos data-* para dibujar
     la zona en el mapa y copia el contenido de la ficha al diálogo que se abre al pulsarla.
     Usa el atributo "clubHours" del modelo para el horario. Cada cursillo lo pinta facility-map-course.tag. --%>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<c:set var="f" value="${item.facility()}"/>
<c:set var="clubHours" value="${requestScope.clubHours}"/>
<%-- Destinos de los botones "Reservar" y "Más información" del diálogo --%>
<c:url var="bookUrl" value="/my-bookings/new"><c:param name="facilityId" value="${f.id()}"/></c:url>
<c:url var="infoUrl" value="/facilities/${f.id()}"/>
<article id="facility-${f.id()}" class="facility-card map-status--${item.status()}"
         data-status="${item.status()}"
         data-type="${f.type().name()}"
         data-reserved="${item.hasReservation()}"
         <c:if test="${f.type().isBookable() and currentRoles.contains('CLIENT')}">data-book-url="${bookUrl}"</c:if>
         data-info-url="${infoUrl}"
         <c:if test="${f.isLocated()}">data-lat="${f.latitude()}" data-lng="${f.longitude()}"</c:if>
         <c:if test="${not empty f.outline()}">data-outline="<c:out value='${f.outline()}'/>"</c:if>>
    <h3 class="facility-card__name"><c:out value="${f.name()}"/></h3>
    <div class="facility-card__body">
        <div class="facility-card__tags">
            <span class="badge facility-card__status"><spring:message code="map.status.${item.status()}"/></span>
            <span class="chip"><spring:message code="facility.${f.type().name()}" text="${f.type().name()}"/></span>
            <c:if test="${f.type().isBookable()}">
                <span class="chip"><spring:message code="map.bookType.${f.type().bookType()}"/></span>
            </c:if>
        </div>

        <section class="facility-card__group">
            <h4 class="facility-card__section"><spring:message code="map.dialog.hours"/></h4>
            <div class="facility-card__row">
                <i class="fa-regular fa-clock facility-card__icon" aria-hidden="true"></i>
                <span class="facility-card__hours">${clubHours.opening()} – ${clubHours.closing()}</span>
            </div>
        </section>

        <%-- Sin reservas posibles, los cursillos y las reservas solo aparecen si hay algo que enseñar --%>
        <c:if test="${f.type().isBookable() or not empty item.todayCourses()}">
        <section class="facility-card__group">
            <h4 class="facility-card__section"><spring:message code="map.courses.today"/></h4>
            <c:choose>
                <c:when test="${empty item.todayCourses()}">
                    <p class="facility-card__none"><spring:message code="map.courses.none"/></p>
                </c:when>
                <c:otherwise>
                    <ul class="facility-card__courses">
                        <c:forEach var="curso" items="${item.todayCourses()}">
                            <t:facility-map-course course="${curso}"/>
                        </c:forEach>
                    </ul>
                </c:otherwise>
            </c:choose>
        </section>
        </c:if>

        <c:if test="${f.type().isBookable()}">
        <section class="facility-card__group">
            <%-- TODO: esta lista reutiliza las clases de los cursillos (facility-card__course...): renombrarlas
                 a algo genérico para que no confundan --%>
            <h4 class="facility-card__section"><spring:message code="map.bookings.today"/></h4>
            <c:choose>
                <c:when test="${empty item.bookingsToday()}">
                    <p class="facility-card__none"><spring:message code="map.bookings.none"/></p>
                </c:when>
                <c:otherwise>
                    <ul class="facility-card__courses">
                        <c:forEach var="reserva" items="${item.bookingsToday()}">
                            <li class="facility-card__course">
                                <div class="facility-card__time facility-card__time--booking ${reserva.mine() ? 'facility-card__time--mine' : ''}">
                                    <strong>${reserva.start()}</strong>
                                    <span>${reserva.end()}</span>
                                </div>
                                <div class="facility-card__course-info">
                                    <%-- Quién: el usuario si está en ella; si no, los socios (solo administradores) --%>
                                    <span class="facility-card__course-name">
                                        <c:choose>
                                            <c:when test="${reserva.mine()}"><spring:message code="map.status.MINE"/></c:when>
                                            <c:when test="${not empty reserva.clientNames()}">
                                                <c:set var="nombres"><c:forEach var="nombre" items="${reserva.shownNames()}" varStatus="n">${n.first ? '' : ', '}<c:out value="${nombre}"/></c:forEach></c:set>
                                                <c:choose>
                                                    <c:when test="${reserva.hiddenNames() > 0}">
                                                        <spring:message code="booking.timeline.more" arguments="${nombres}|${reserva.hiddenNames()}" argumentSeparator="|"/>
                                                    </c:when>
                                                    <c:otherwise>${nombres}</c:otherwise>
                                                </c:choose>
                                            </c:when>
                                            <c:otherwise><spring:message code="map.status.RESERVED"/></c:otherwise>
                                        </c:choose>
                                    </span>
                                    <%-- Cuántos: el tamaño del grupo o las plazas ocupadas de las que hay --%>
                                    <span class="facility-card__course-days">
                                        <c:choose>
                                            <c:when test="${reserva.group()}"><spring:message code="booking.timeline.group" arguments="${reserva.people()}"/></c:when>
                                            <c:otherwise><spring:message code="map.bookings.places" arguments="${reserva.people()},${f.capacity()}"/></c:otherwise>
                                        </c:choose>
                                    </span>
                                    <c:if test="${reserva.inProgress()}">
                                        <span class="facility-card__course-days">
                                            <i class="fa-solid fa-circle-play" aria-hidden="true"></i>
                                            <spring:message code="map.bookings.now"/>
                                        </span>
                                    </c:if>
                                </div>
                            </li>
                        </c:forEach>
                    </ul>
                </c:otherwise>
            </c:choose>
        </section>
        </c:if>
    </div>
</article>
