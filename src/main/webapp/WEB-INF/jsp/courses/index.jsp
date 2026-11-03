<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<%--
    Listado de cursos para el administrador.

    Modelo esperado:
      courses   List<CourseDto>  todos los cursos, con su ocupación
      today     LocalDate        fecha de hoy, para saber si el curso ha empezado o terminado
      days      Set<DayOfWeek>   días que se muestran (lunes a sábado)
      mensajeOk          String                     aviso de éxito (flash)
      cancelledBookings  List<CancelledBookingDto>  reservas que ha cancelado el curso recién creado (flash);
                                                    si hay alguna se muestran en un diálogo al cargar

    El filtro por estado se hace en el navegador (courses/filter.js) sobre las filas con data-status.
--%>
<t:layout titleKey="course.list.title" wide="true">
    <c:if test="${not empty mensajeOk}">
        <t:alert tipo="ok" mensaje="${mensajeOk}" toast="true"/>
    </c:if>

    <div class="page-header">
        <h1><spring:message code="course.list.title"/></h1>
        <a class="btn btn-primary" href="<c:url value='/courses/new'/>"><spring:message code="course.new"/></a>
    </div>

    <%-- Número de cursos por estado, para los contadores del filtro --%>
    <c:set var="countIN_PROGRESS" value="${0}"/>
    <c:set var="countUPCOMING" value="${0}"/>
    <c:set var="countENDED" value="${0}"/>
    <c:forEach var="course" items="${courses}">
        <c:choose>
            <c:when test="${course.hasEnded(today)}"><c:set var="countENDED" value="${countENDED + 1}"/></c:when>
            <c:when test="${today.isBefore(course.schedule().startDate())}"><c:set var="countUPCOMING" value="${countUPCOMING + 1}"/></c:when>
            <c:otherwise><c:set var="countIN_PROGRESS" value="${countIN_PROGRESS + 1}"/></c:otherwise>
        </c:choose>
    </c:forEach>

    <c:choose>
        <c:when test="${empty courses}">
            <div class="card empty-state"><spring:message code="course.list.empty"/></div>
        </c:when>
        <c:otherwise>
            <div class="filter-chips" role="group" aria-label="<spring:message code='course.filter.label'/>">
                <button type="button" class="filter-chip" data-filter="ALL" aria-pressed="true">
                    <spring:message code="course.filter.ALL"/> <span>${courses.size()}</span>
                </button>
                <c:forEach var="state" items="IN_PROGRESS,UPCOMING,ENDED">
                    <c:if test="${pageScope['count'.concat(state)] > 0}">
                        <button type="button" class="filter-chip" data-filter="${state}" aria-pressed="false">
                            <spring:message code="course.state.${state}"/> <span>${pageScope['count'.concat(state)]}</span>
                        </button>
                    </c:if>
                </c:forEach>
            </div>

            <div class="table-card">
                <table class="data-table course-table">
                    <thead>
                        <tr>
                            <th><spring:message code="course.name"/></th>
                            <th><spring:message code="course.schedule"/></th>
                            <th><spring:message code="course.occupancy"/></th>
                            <th><spring:message code="course.status"/></th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:forEach var="course" items="${courses}">
                            <c:set var="schedule" value="${course.schedule()}"/>
                            <c:choose>
                                <c:when test="${course.hasEnded(today)}"><c:set var="state" value="ENDED"/></c:when>
                                <c:when test="${today.isBefore(schedule.startDate())}"><c:set var="state" value="UPCOMING"/></c:when>
                                <c:otherwise><c:set var="state" value="IN_PROGRESS"/></c:otherwise>
                            </c:choose>
                            <tr data-status="${state}">
                                <td>
                                    <span class="cell-primary"><c:out value="${course.name()}"/></span>
                                    <span class="cell-secondary">
                                        <c:out value="${course.facilityName()}"/> &middot;
                                        <c:choose>
                                            <c:when test="${empty course.instructorName()}"><spring:message code="course.instructor.none"/></c:when>
                                            <c:otherwise><c:out value="${course.instructorName()}"/></c:otherwise>
                                        </c:choose>
                                    </span>
                                </td>
                                <td><%@ include file="course-schedule.jspf" %></td>
                                <td class="course-table__occupancy">
                                    <span class="cell-primary"><spring:message code="course.occupancy.value"
                                            arguments="${course.enrolled()},${course.capacity()}"/></span>
                                    <span class="balance-bar occupancy-bar ${course.hasFreeSeat() ? '' : 'occupancy-bar--full'}" aria-hidden="true">
                                        <span style="width: ${course.enrolled() * 100 / course.capacity()}%"></span>
                                    </span>
                                    <c:if test="${course.waiting() > 0}">
                                        <span class="cell-secondary"><spring:message code="course.waiting" arguments="${course.waiting()}"/></span>
                                    </c:if>
                                </td>
                                <td><span class="badge badge-${state}"><spring:message code="course.state.${state}"/></span></td>
                            </tr>
                        </c:forEach>
                    </tbody>
                </table>
                <p class="empty-state" data-filter-empty hidden><spring:message code="course.filter.empty"/></p>
            </div>
        </c:otherwise>
    </c:choose>

    <c:if test="${not empty cancelledBookings}">
        <t:modal id="cancelled-bookings-modal" titleKey="course.cancelledBookings.title">
            <jsp:attribute name="actions">
                <button type="submit" class="btn btn-primary" value="accept" autofocus><spring:message code="common.close"/></button>
            </jsp:attribute>
            <jsp:body>
                <p><spring:message code="course.cancelledBookings.intro" arguments="${cancelledBookings.size()}"/></p>
                <ul class="cancelled-bookings-list">
                    <c:forEach var="b" items="${cancelledBookings}">
                        <c:set var="bookingDate"><t:date-label value="${b.start()}"/></c:set>
                        <li>
                            <spring:message code="course.cancelledBookings.item"
                                            arguments="${b.clientName()};${b.facilityName()};${bookingDate};${b.start().toLocalTime()};${b.end().toLocalTime()}"
                                            argumentSeparator=";"/>
                        </li>
                    </c:forEach>
                </ul>
            </jsp:body>
        </t:modal>
        <script src="<c:url value='/resources/scripts/modal.js'/>"></script>
        <script>abrirModal('cancelled-bookings-modal');</script>
    </c:if>

    <script src="<c:url value='/resources/scripts/courses/filter.js'/>"></script>
</t:layout>
