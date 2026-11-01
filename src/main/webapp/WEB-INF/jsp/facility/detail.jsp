<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<%--
    Vista de una instalación: su calendario semanal y, debajo, sus cursos. Aquí irá también lo que se
    añada a la instalación (reservas, bonos...); para que aparezca en el calendario basta con un
    FacilityOccupancySource nuevo.

    Modelo esperado:
      facility      FacilityDto        instalación consultada
      courses       List<CourseDto>    cursos que se imparten en ella
      timeline      FacilityTimeline   calendario de la semana mostrada
      previousWeek  LocalDate          fecha de la semana anterior
      nextWeek      LocalDate          fecha de la semana siguiente
      isCurrentWeek boolean            si la semana mostrada es la de hoy
      slotKinds     List<SlotKind>     tipos de ocupación, para la leyenda
      today         LocalDate          fecha de hoy
      now           LocalTime          hora actual, para la línea del calendario
      days          Set<DayOfWeek>     días que se muestran en los horarios de los cursos (lunes a sábado)
--%>
<t:layout titleKey="facility.detail.title" wide="true">
    <div class="page-header">
        <h1><c:out value="${facility.name()}"/></h1>
        <div class="actions">
            <c:if test="${facility.isPool() and (currentRoles.contains('ADMIN') or currentRoles.contains('EMPLOYEE'))}">
                <a class="btn" href="<c:url value='/facilities/${facility.id()}/measurements'/>"><spring:message code="facility.list.history"/></a>
            </c:if>
            <c:if test="${currentRoles.contains('ADMIN')}">
                <a class="btn btn-primary" href="<c:url value='/courses/new'><c:param name='facilityId' value='${facility.id()}'/></c:url>"><spring:message code="course.new"/></a>
            </c:if>
            <a class="btn" href="<c:url value='/facilities'/>"><spring:message code="common.back"/></a>
        </div>
    </div>
    <p class="page-header__subtitle">
        <span class="chip ${facility.isPool() ? 'chip--primary' : ''}">
            <spring:message code="facility.${facility.type().name()}" text="${facility.type().name()}"/>
        </span>
        <span class="chip">
            <i class="fa-solid fa-users" aria-hidden="true"></i>
            <spring:message code="facility.detail.capacity" arguments="${facility.capacity()}"/>
        </span>
        <span class="chip">
            <c:choose>
                <c:when test="${facility.type().allowsConcurrentCourses()}"><spring:message code="facility.detail.concurrent"/></c:when>
                <c:otherwise><spring:message code="facility.detail.exclusive"/></c:otherwise>
            </c:choose>
        </span>
    </p>

    <div class="week-bar">
        <h2 class="week-bar__title"><spring:message code="facility.timeline.title"/></h2>
        <nav class="week-bar__nav" aria-label="<spring:message code='facility.timeline.nav'/>">
            <spring:message code="facility.timeline.previous" var="txtPrevious"/>
            <spring:message code="facility.timeline.next" var="txtNext"/>
            <a class="btn-icon" href="<c:url value='/facilities/${facility.id()}'><c:param name='week' value='${previousWeek}'/></c:url>"
               aria-label="${txtPrevious}" title="${txtPrevious}"><i class="fa-solid fa-chevron-left" aria-hidden="true"></i></a>
            <span class="week-bar__range">
                <t:date-short value="${timeline.weekStart()}" withYear="${timeline.weekStart().year != timeline.weekEnd().year}"/>
                &ndash; <t:date-short value="${timeline.weekEnd()}" withYear="${true}"/>
            </span>
            <a class="btn-icon" href="<c:url value='/facilities/${facility.id()}'><c:param name='week' value='${nextWeek}'/></c:url>"
               aria-label="${txtNext}" title="${txtNext}"><i class="fa-solid fa-chevron-right" aria-hidden="true"></i></a>
            <c:if test="${not isCurrentWeek}">
                <a class="btn btn-sm" href="<c:url value='/facilities/${facility.id()}'/>"><spring:message code="facility.timeline.today"/></a>
            </c:if>
        </nav>
    </div>

    <div class="table-card">
        <t:week-timeline timeline="${timeline}" today="${today}" now="${now}" kinds="${slotKinds}"/>
    </div>

    <h2 class="section-title"><spring:message code="facility.detail.courses"/></h2>

    <c:choose>
        <c:when test="${empty courses}">
            <div class="card empty-state"><spring:message code="facility.detail.courses.empty"/></div>
        </c:when>
        <c:otherwise>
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
                            <tr>
                                <td>
                                    <span class="cell-primary"><c:out value="${course.name()}"/></span>
                                    <span class="cell-secondary">
                                        <c:choose>
                                            <c:when test="${empty course.instructorName()}"><spring:message code="course.instructor.none"/></c:when>
                                            <c:otherwise><c:out value="${course.instructorName()}"/></c:otherwise>
                                        </c:choose>
                                    </span>
                                </td>
                                <td><%@ include file="/WEB-INF/jsp/courses/course-schedule.jspf" %></td>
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
            </div>
        </c:otherwise>
    </c:choose>
</t:layout>
