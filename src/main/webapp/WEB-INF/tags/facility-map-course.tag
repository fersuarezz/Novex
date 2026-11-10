<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="course" required="true" type="giis.ips.domain.model.course.Course" %>
<%-- Un cursillo de hoy en la ficha del mapa (facility-map-item.tag): horario, nombre y fechas.
     Si dura más de un día muestra también los días de la semana en que se imparte.
     Usa el atributo "dias" del modelo (lunes a sábado). --%>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<c:set var="horario" value="${course.schedule()}"/>
<c:set var="unDia" value="${horario.startDate() == horario.endDate()}"/>

<li class="facility-card__course">
    <div class="facility-card__time">
        <strong>${horario.startTime()}</strong>
        <span>${horario.endTime()}</span>
    </div>
    <div class="facility-card__course-info">
        <span class="facility-card__course-name"><c:out value="${course.name()}"/></span>

        <%-- Días de la semana: se marcan los que tienen sesión --%>
        <c:if test="${not unDia}">
            <div class="chip-group facility-card__weekdays">
                <c:forEach var="dia" items="${requestScope.dias}">
                    <spring:message code="day.${dia}" var="nombreDia"/>
                    <span class="chip chip--day ${horario.days().contains(dia) ? 'chip--active' : ''}"
                          title="${nombreDia}"><spring:message code="day.short.${dia}"/></span>
                </c:forEach>
            </div>
        </c:if>

        <%-- Fechas: "Solo hoy" o "Del ... al ..." --%>
        <span class="facility-card__course-days">
            <i class="fa-regular fa-calendar" aria-hidden="true"></i>
            <c:choose>
                <c:when test="${unDia}">
                    <spring:message code="map.course.oneDay"/>
                </c:when>
                <c:otherwise>
                    <c:set var="desde"><t:date-label value="${horario.startDate()}"/></c:set>
                    <c:set var="hasta"><t:date-label value="${horario.endDate()}"/></c:set>
                    <spring:message code="map.course.period" arguments="${desde},${hasta}"/>
                </c:otherwise>
            </c:choose>
        </span>
    </div>
</li>
