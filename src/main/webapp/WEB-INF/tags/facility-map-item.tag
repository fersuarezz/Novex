<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="item" required="true" type="giis.ips.domain.model.facility.map.FacilityMapItemDto" %>
<%-- Ficha de una instalación: estado actual, tipo, reserva, horario de hoy y cursillos de hoy
     (con su horario y los días en que se imparten).
     No se muestra en la página: resources/scripts/facility/map.js lee los atributos data-* para dibujar
     la zona en el mapa y copia el contenido de la ficha al diálogo que se abre al pulsarla.
     Usa el atributo "clubHours" del modelo para el horario. --%>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<c:set var="f" value="${item.facility()}"/>
<c:set var="clubHours" value="${requestScope.clubHours}"/>
<c:url var="bookUrl" value="/bookings/new"><c:param name="facilityId" value="${f.id()}"/></c:url>
<article id="facility-${f.id()}" class="facility-card"
         style="--status-color: var(--map-status-${item.status()});"
         data-facility-id="${f.id()}"
         data-status="${item.status()}"
         data-reserved="${item.hasReservation()}"
         data-book-url="${bookUrl}"
         <c:if test="${f.isLocated()}">data-lat="${f.latitude()}" data-lng="${f.longitude()}"</c:if>
         <c:if test="${not empty f.outline()}">data-outline="<c:out value='${f.outline()}'/>"</c:if>>
    <h3 class="facility-card__name"><c:out value="${f.name()}"/></h3>
    <div class="facility-card__body">
        <div class="facility-card__tags">
            <span class="badge facility-card__status"><spring:message code="map.status.${item.status()}"/></span>
            <span class="chip"><spring:message code="facility.${f.type().name()}" text="${f.type().name()}"/></span>
            <c:if test="${item.hasReservation()}">
                <span class="chip chip--primary">
                    <i class="fa-solid fa-bookmark" aria-hidden="true"></i>
                    <spring:message code="map.reserved"/>
                </span>
            </c:if>
        </div>

        <section class="facility-card__group">
            <h4 class="facility-card__section"><spring:message code="map.dialog.hours"/></h4>
            <div class="facility-card__row">
                <i class="fa-regular fa-clock facility-card__icon" aria-hidden="true"></i>
                <span class="facility-card__hours">${clubHours.opening()} – ${clubHours.closing()}</span>
            </div>
        </section>

        <section class="facility-card__group">
            <h4 class="facility-card__section"><spring:message code="map.courses.today"/></h4>
            <c:choose>
                <c:when test="${empty item.todayCourses()}">
                    <p class="facility-card__none"><spring:message code="map.courses.none"/></p>
                </c:when>
                <c:otherwise>
                    <ul class="facility-card__courses">
                        <c:forEach var="curso" items="${item.todayCourses()}">
                            <li class="facility-card__course">
                                <div class="facility-card__time">
                                    <strong>${curso.startTime()}</strong>
                                    <span>${curso.endTime()}</span>
                                </div>
                                <div class="facility-card__course-info">
                                    <span class="facility-card__course-name"><c:out value="${curso.name()}"/></span>
                                    <c:if test="${curso.startDate() != curso.endDate()}">
                                        <div class="chip-group facility-card__weekdays">
                                            <c:forEach var="dia" items="${requestScope.dias}">
                                                <spring:message code="day.${dia}" var="nombreDia"/>
                                                <span class="chip chip--day ${curso.activeDays().contains(dia) ? 'chip--active' : ''}"
                                                      title="${nombreDia}"><spring:message code="day.short.${dia}"/></span>
                                            </c:forEach>
                                        </div>
                                    </c:if>
                                    <span class="facility-card__course-days">
                                        <i class="fa-regular fa-calendar" aria-hidden="true"></i>
                                        <c:choose>
                                            <c:when test="${curso.startDate() == curso.endDate()}">
                                                <spring:message code="map.course.oneDay"/>
                                            </c:when>
                                            <c:otherwise>
                                                <c:set var="desde"><t:date-label value="${curso.startDate()}"/></c:set>
                                                <c:set var="hasta"><t:date-label value="${curso.endDate()}"/></c:set>
                                                <spring:message code="map.course.period" arguments="${desde},${hasta}"/>
                                            </c:otherwise>
                                        </c:choose>
                                    </span>
                                </div>
                            </li>
                        </c:forEach>
                    </ul>
                </c:otherwise>
            </c:choose>
        </section>
    </div>
</article>
