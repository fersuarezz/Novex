<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<%--
    Alta de un curso.

    Modelo esperado:
      course        CourseForm           datos del formulario (vacíos al abrirlo, rellenos al volver con error)
      facilities    List<FacilityDto>    instalaciones donde puede impartirse
      instructors   List<EmployeeDto>    entrenadores activos
      days          Set<DayOfWeek>       días que se pueden elegir (lunes a sábado)
      hours         List<LocalTime>      horas de comienzo posibles
      openingHours  ClubHours            horario del club, para la ayuda del formulario
      error         String               error de validación, si lo hay

    Peticiones:
      POST /courses   crear
--%>
<t:layout titleKey="course.new.title">
    <div class="page-header">
        <h1><spring:message code="course.new.title"/></h1>
    </div>

    <c:if test="${not empty error}">
        <t:alert tipo="error" mensaje="${error}"/>
    </c:if>

    <form method="post" action="<c:url value='/courses'/>" class="course-form">
        <section class="form-card" aria-labelledby="course-general-title">
            <h2 id="course-general-title" class="form-card__title">
                <i class="fa-solid fa-graduation-cap" aria-hidden="true"></i>
                <spring:message code="course.form.general"/>
            </h2>
            <div class="form-grid">
                <label class="form-field form-field--full">
                    <spring:message code="course.name"/>
                    <input type="text" name="name" maxlength="150" required autocomplete="off"
                           value="<c:out value='${course.name()}'/>">
                </label>

                <label class="form-field">
                    <spring:message code="course.facility"/>
                    <select name="facilityId" id="facility" required>
                        <option value="" disabled ${empty course.facilityId() ? 'selected' : ''}>
                            <spring:message code="course.form.chooseFacility"/>
                        </option>
                        <c:forEach var="f" items="${facilities}">
                            <option value="${f.id()}" data-capacity="${f.capacity()}"
                                ${course.facilityId() == f.id() ? 'selected' : ''}>
                                <c:out value="${f.name()}"/> (<spring:message code="course.form.facilityCapacity" arguments="${f.capacity()}"/>)
                            </option>
                        </c:forEach>
                    </select>
                </label>

                <label class="form-field">
                    <spring:message code="course.instructor"/>
                    <select name="instructorId" required>
                        <option value="" disabled ${empty course.instructorId() ? 'selected' : ''}>
                            <spring:message code="course.form.chooseInstructor"/>
                        </option>
                        <c:forEach var="i" items="${instructors}">
                            <option value="${i.id()}" ${course.instructorId() == i.id() ? 'selected' : ''}>
                                <c:out value="${i.name()} ${i.surname()}"/>
                            </option>
                        </c:forEach>
                    </select>
                    <c:if test="${empty instructors}">
                        <small class="muted"><spring:message code="course.form.noInstructors"/></small>
                    </c:if>
                </label>

                <label class="form-field">
                    <spring:message code="course.capacity"/>
                    <input type="number" name="capacity" id="capacity" min="1" step="1" required
                           value="${course.capacity()}">
                    <small class="muted" id="capacity-help" data-template="<spring:message code='course.form.capacityHelp' htmlEscape='true'/>">
                        <spring:message code="course.form.capacityHelpDefault"/>
                    </small>
                </label>
            </div>
        </section>

        <section class="form-card" aria-labelledby="course-schedule-title">
            <h2 id="course-schedule-title" class="form-card__title">
                <i class="fa-solid fa-calendar-days" aria-hidden="true"></i>
                <spring:message code="course.form.schedule"/>
            </h2>
            <p class="form-card__help">
                <spring:message code="course.form.scheduleHelp" arguments="${openingHours.opening()},${openingHours.closing()}"/>
            </p>
            <div class="form-grid">
                <label class="form-field">
                    <spring:message code="course.form.startDate"/>
                    <input type="date" name="startDate" required value="${course.startDate()}">
                </label>
                <label class="form-field">
                    <spring:message code="course.form.endDate"/>
                    <input type="date" name="endDate" required value="${course.endDate()}">
                </label>

                <fieldset class="form-days-field form-field--full">
                    <legend><spring:message code="course.form.days"/></legend>
                    <div class="form-days">
                        <c:forEach var="day" items="${days}">
                            <label class="day-toggle">
                                <input type="checkbox" name="days" value="${day}"
                                    ${course.days().contains(day) ? 'checked' : ''}>
                                <span class="day-toggle__label" aria-hidden="true"><spring:message code="day.short.${day}"/></span>
                                <span class="visually-hidden"><spring:message code="day.${day}"/></span>
                            </label>
                        </c:forEach>
                    </div>
                </fieldset>

                <label class="form-field">
                    <spring:message code="course.form.startTime"/>
                    <select name="startTime" required>
                        <option value="" disabled ${empty course.startTime() ? 'selected' : ''}>&mdash;</option>
                        <c:forEach var="hour" items="${hours}">
                            <option value="${hour}" ${course.startTime() == hour ? 'selected' : ''}>${hour}</option>
                        </c:forEach>
                    </select>
                </label>
                <label class="form-field">
                    <spring:message code="course.form.duration"/>
                    <input type="number" name="durationMin" min="15" step="15" required value="${course.durationMin()}">
                </label>
            </div>
        </section>

        <div class="actions actions--right form-actions-bar">
            <a class="btn" href="<c:url value='/courses'/>"><spring:message code="common.cancel"/></a>
            <button type="submit" class="btn btn-primary"><spring:message code="course.create"/></button>
        </div>
    </form>

    <script src="<c:url value='/resources/scripts/courses/form.js'/>"></script>
</t:layout>
