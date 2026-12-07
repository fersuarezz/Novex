<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>

<%@ attribute name="id" required="true" %>
<%@ attribute name="action" required="true" %>

<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>

<form id="${id}" method="post" action="${action}" class="employee-form">
    <section class="form-section" aria-labelledby="${id}-personal">
        <h3 id="${id}-personal" class="form-section__title">
            <i class="fa-solid fa-user" aria-hidden="true"></i>
            <spring:message code="employee.form.section.personal"/>
        </h3>
        <div class="form-grid">
            <label class="form-field">
                <spring:message code="employee.form.name"/>
                <input type="text" name="name" value="${employee.name()}" required autocomplete="off"/>
            </label>
            <label class="form-field">
                <spring:message code="employee.form.surname"/>
                <input type="text" name="surname" value="${employee.surname()}" required autocomplete="off"/>
            </label>
            <label class="form-field">
                <spring:message code="employee.form.nif"/>
                <input type="text" name="nif" value="${employee.nif()}" required pattern="\d{8}[A-Z]"
                       maxlength="9" placeholder="12345678A" autocomplete="off"/>
            </label>
            <label class="form-field">
                <spring:message code="employee.form.email"/>
                <input type="email" name="email" value="${employee.email()}" required
                       placeholder="nombre@empresa.com" autocomplete="off"/>
            </label>
            <label class="form-field form-field--full" data-creation-only>
                <spring:message code="employee.form.password"/>
                <input type="password" name="password" minlength="8" autocomplete="new-password" data-creation-required/>
                <small class="muted"><spring:message code="employee.form.password.help"/></small>
            </label>
            <label class="form-field form-field--full form-check" data-creation-only>
                <input type="checkbox" name="instructor"/>
                <span><spring:message code="employee.form.instructor"/></span>
                <small class="muted"><spring:message code="employee.form.instructor.help"/></small>
            </label>
        </div>
    </section>

    <section class="form-section" aria-labelledby="${id}-workday">
        <h3 id="${id}-workday" class="form-section__title">
            <i class="fa-solid fa-calendar-days" aria-hidden="true"></i>
            <spring:message code="employee.form.section.workday"/>
        </h3>
        <div class="form-grid">
            <label class="form-field">
                <spring:message code="employee.form.workday"/>
                <select name="workdayType" required>
                    <c:forEach var="tipo" items="${tipos}">
                        <option value="${tipo}" ${employee.workdayType() == tipo ? 'selected' : ''}>
                            <spring:message code="workday.${tipo}"/>
                        </option>
                    </c:forEach>
                </select>
            </label>
            <label class="form-field">
                <spring:message code="employee.form.startTime"/>
                <select name="startTime" required>
                    <c:forEach var="hora" items="${horas}">
                        <option value="${hora}" ${employee.startTime() == hora ? 'selected' : ''}>${hora}</option>
                    </c:forEach>
                </select>
            </label>

            <fieldset class="form-days-field form-field--full">
                <legend><spring:message code="employee.form.daysOfWork"/></legend>
                <div class="form-days">
                    <c:forEach var="dia" items="${dias}">
                        <label class="day-toggle">
                            <input type="checkbox"
                                   name="activeDays"
                                   value="${dia}"
                                ${employee.activeDays().contains(dia) ? 'checked' : ''} />
                            <span class="day-toggle__label" aria-hidden="true"><spring:message code="day.short.${dia}"/></span>
                            <span class="visually-hidden"><spring:message code="day.${dia}"/></span>
                        </label>
                    </c:forEach>
                </div>
            </fieldset>

            <label class="form-field">
                <spring:message code="employee.form.contractStartDate"/>
                <input type="date" name="contractStartDate" value="${employee.contractStartDate()}" required/>
            </label>
            <label class="form-field">
                <spring:message code="employee.form.contractEndDate"/>
                <input type="date" name="contractEndDate" value="${employee.contractEndDate()}" required/>
            </label>
        </div>
    </section>
</form>
