<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<%--
    Cursos del cliente: aquellos en los que está inscrito o espera plaza, y los que todavía puede pedir.

    Modelo esperado:
      mine       List<ClientCourseDto>  cursos del cliente: course(), status(), waitlistPosition()
      available  List<CourseDto>        cursos sin terminar en los que el cliente no está
      today      LocalDate              fecha de hoy
      days       Set<DayOfWeek>         días que se muestran (lunes a sábado)
      mensajeOk  String                 aviso de éxito (flash)
      error      String                 aviso de error (flash)

    Peticiones:
      POST /my-courses/{id}/enroll       inscribirse (con plaza o en la lista de espera)
      POST /my-courses/{id}/unsubscribe  darse de baja
--%>
<t:layout titleKey="course.mine.page.title" wide="true">
    <c:if test="${not empty mensajeOk}">
        <t:alert tipo="ok" mensaje="${mensajeOk}" toast="true"/>
    </c:if>
    <c:if test="${not empty error}">
        <t:alert tipo="error" mensaje="${error}"/>
    </c:if>

    <div class="page-header">
        <h1><spring:message code="course.mine.page.title"/></h1>
    </div>

    <h2 class="section-title section-title--list"><spring:message code="course.mine.title"/></h2>
    <div class="table-card">
        <c:choose>
            <c:when test="${empty mine}">
                <p class="empty-state"><spring:message code="course.mine.empty"/></p>
            </c:when>
            <c:otherwise>
                <table class="data-table">
                    <thead>
                        <tr>
                            <th><spring:message code="course.name"/></th>
                            <th><spring:message code="course.schedule"/></th>
                            <th><spring:message code="course.status"/></th>
                            <th class="col-actions"></th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:forEach var="m" items="${mine}">
                            <c:set var="course" value="${m.course()}"/>
                            <tr>
                                <td>
                                    <span class="cell-primary"><c:out value="${course.name()}"/></span>
                                    <span class="cell-secondary"><c:out value="${course.facilityName()}"/></span>
                                </td>
                                <td><%@ include file="course-schedule.jspf" %></td>
                                <td>
                                    <c:choose>
                                        <c:when test="${course.hasEnded(today)}">
                                            <span class="badge badge-ENDED"><spring:message code="course.state.ENDED"/></span>
                                        </c:when>
                                        <c:otherwise>
                                            <span class="badge badge-${m.status()}"><spring:message code="course.subscription.${m.status()}"/></span>
                                            <c:if test="${m.status() == 'WAITLIST'}">
                                                <span class="cell-secondary"><spring:message code="course.waitlistPosition" arguments="${m.waitlistPosition()}"/></span>
                                            </c:if>
                                        </c:otherwise>
                                    </c:choose>
                                </td>
                                <td class="col-actions">
                                    <c:if test="${not course.hasEnded(today)}">
                                        <form method="post" action="<c:url value='/my-courses/${course.id()}/unsubscribe'/>"
                                              data-confirm-msg="<spring:message code='course.unsubscribe.confirm' htmlEscape='true'/>">
                                            <button type="submit" class="btn btn-sm btn-danger"><spring:message code="course.unsubscribe"/></button>
                                        </form>
                                    </c:if>
                                </td>
                            </tr>
                        </c:forEach>
                    </tbody>
                </table>
            </c:otherwise>
        </c:choose>
    </div>

    <h2 class="section-title"><spring:message code="course.available.title"/></h2>
    <div class="table-card">
        <c:choose>
            <c:when test="${empty available}">
                <p class="empty-state"><spring:message code="course.available.empty"/></p>
            </c:when>
            <c:otherwise>
                <table class="data-table">
                    <thead>
                        <tr>
                            <th><spring:message code="course.name"/></th>
                            <th><spring:message code="course.schedule"/></th>
                            <th><spring:message code="course.places"/></th>
                            <th class="col-actions"></th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:forEach var="course" items="${available}">
                            <tr>
                                <td>
                                    <span class="cell-primary"><c:out value="${course.name()}"/></span>
                                    <span class="cell-secondary">
                                        <c:out value="${course.facilityName()}"/>
                                        <c:if test="${not empty course.instructorName()}"> &middot; <c:out value="${course.instructorName()}"/></c:if>
                                    </span>
                                </td>
                                <td><%@ include file="course-schedule.jspf" %></td>
                                <td>
                                    <c:choose>
                                        <c:when test="${course.hasFreeSeat()}">
                                            <spring:message code="course.places.free" arguments="${course.capacity() - course.enrolled()},${course.capacity()}"/>
                                        </c:when>
                                        <c:otherwise>
                                            <span class="badge badge-WAITLIST"><spring:message code="course.places.full"/></span>
                                            <span class="cell-secondary"><spring:message code="course.waiting" arguments="${course.waiting()}"/></span>
                                        </c:otherwise>
                                    </c:choose>
                                </td>
                                <td class="col-actions">
                                    <form method="post" action="<c:url value='/my-courses/${course.id()}/enroll'/>">
                                        <button type="submit" class="btn btn-sm ${course.hasFreeSeat() ? 'btn-primary' : ''}">
                                            <spring:message code="${course.hasFreeSeat() ? 'course.enroll' : 'course.enroll.waitlist'}"/>
                                        </button>
                                    </form>
                                </td>
                            </tr>
                        </c:forEach>
                    </tbody>
                </table>
            </c:otherwise>
        </c:choose>
    </div>

    <t:modal id="confirm-modal" titleKey="modal.confirm.title">
        <jsp:attribute name="actions">
            <button type="submit" class="btn" value="cancel" autofocus><spring:message code="common.cancel"/></button>
            <button type="submit" class="btn btn-danger" value="accept"><spring:message code="common.confirm"/></button>
        </jsp:attribute>
        <jsp:body>
            <p data-modal-message></p>
        </jsp:body>
    </t:modal>

    <script src="<c:url value='/resources/scripts/modal.js'/>"></script>
    <script src="<c:url value='/resources/scripts/courses/confirm-forms.js'/>"></script>
</t:layout>
