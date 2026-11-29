<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<%--
    Alquiler de una instalación a una empresa externa, que hace el administrador por ella.

    Modelo esperado:
      rental        RentalForm           datos del formulario (vacíos al abrirlo, rellenos al volver con error)
      facilities    List<FacilityDto>    instalaciones que se pueden alquilar (las reservables)
      companies     List<CompanyDto>     empresas habituales (que ya han alquilado), para elegirlas sin escribir sus datos
      firstDate     LocalDate            primer día que se puede alquilar (mañana)
      openingHours  ClubHours            horario del club, para la ayuda del formulario
      error         String               por qué no se ha podido alquilar, si lo hay
      (rentals/form.js consulta GET /api/rentals/date-check al elegir el día y GET /api/rentals/quote con
       instalación y día, avisa si el CIF ya es de una empresa habitual y oculta los datos de empresa nueva al
       elegir una habitual)

    Peticiones:
      POST /rentals   alquilar
--%>
<t:layout titleKey="rental.new.title">
    <div class="page-header">
        <h1><spring:message code="rental.new.title"/></h1>
    </div>

    <c:if test="${not empty error}">
        <t:alert tipo="error" mensaje="${error}"/>
    </c:if>

    <form method="post" action="<c:url value='/rentals'/>" class="rental-form"
          data-quote-url="<c:url value='/api/rentals/quote'/>"
          data-date-check-url="<c:url value='/api/rentals/date-check'/>">
        <section class="form-card" aria-labelledby="rental-day-title">
            <h2 id="rental-day-title" class="form-card__title">
                <spring:message code="rental.form.day"/>
            </h2>
            <p class="form-card__help">
                <spring:message code="rental.form.dayHelp" arguments="${openingHours.opening()},${openingHours.closing()}"/>
            </p>
            <div class="form-grid">
                <label class="form-field">
                    <spring:message code="rental.facility"/>
                    <select name="facilityId" id="rental-facility" required>
                        <option value="" disabled ${empty rental.facilityId() ? 'selected' : ''}>
                            <spring:message code="rental.form.chooseFacility"/>
                        </option>
                        <c:forEach var="f" items="${facilities}">
                            <option value="${f.id()}" ${rental.facilityId() == f.id() ? 'selected' : ''}>
                                <c:out value="${f.name()}"/>
                            </option>
                        </c:forEach>
                    </select>
                </label>
                <label class="form-field">
                    <spring:message code="rental.date"/>
                    <input type="date" name="date" id="rental-date" required min="${firstDate}" value="${rental.date()}"
                           aria-describedby="rental-date-error">
                    <span class="field-error" id="rental-date-error" role="alert" hidden>
                        <i class="fa-solid fa-circle-exclamation" aria-hidden="true"></i>
                        <span data-error-text></span>
                    </span>
                </label>
            </div>
        </section>

        <section class="form-card" aria-labelledby="rental-company-title">
            <h2 id="rental-company-title" class="form-card__title">
                <spring:message code="rental.form.company"/>
            </h2>
            <c:if test="${not empty companies}">
                <div class="form-grid">
                    <label class="form-field form-field--full">
                        <spring:message code="rental.company"/>
                        <select name="companyId" id="rental-company">
                            <option value="" ${rental.isNewCompany() ? 'selected' : ''}>
                                <spring:message code="rental.form.newCompany"/>
                            </option>
                            <c:forEach var="co" items="${companies}">
                                <option value="${co.id()}" data-cif="<c:out value='${co.cif()}'/>" ${rental.companyId() == co.id() ? 'selected' : ''}>
                                    <c:out value="${co.name()} (${co.cif()})"/>
                                </option>
                            </c:forEach>
                        </select>
                    </label>
                </div>
            </c:if>
            <%-- Deshabilitado no se valida ni se envía: con una empresa habitual sus datos sobran --%>
            <fieldset class="form-grid rental-new-company" id="rental-new-company" ${rental.isNewCompany() ? '' : 'disabled hidden'}>
                <label class="form-field form-field--full">
                    <spring:message code="rental.companyName"/>
                    <input type="text" name="companyName" maxlength="150" required autocomplete="organization"
                           value="<c:out value='${rental.companyName()}'/>">
                </label>
                <label class="form-field">
                    <spring:message code="rental.companyEmail"/>
                    <input type="email" name="companyEmail" maxlength="255" required autocomplete="email"
                           value="<c:out value='${rental.companyEmail()}'/>">
                </label>
                <label class="form-field">
                    <spring:message code="rental.companyCif"/>
                    <input type="text" name="companyCif" id="rental-cif" maxlength="16" required autocomplete="off"
                           value="<c:out value='${rental.companyCif()}'/>" aria-describedby="rental-cif-error"
                           data-template-exists="<spring:message code='error.rental.companyCifExists' htmlEscape='true'/>">
                    <span class="field-error" id="rental-cif-error" role="alert" hidden>
                        <i class="fa-solid fa-circle-exclamation" aria-hidden="true"></i>
                        <span data-error-text></span>
                    </span>
                </label>
            </fieldset>
        </section>

        <section class="form-card" aria-labelledby="rental-price-title">
            <h2 id="rental-price-title" class="form-card__title">
                <spring:message code="rental.form.price"/>
            </h2>
            <p class="form-card__help" id="rental-quote-help" aria-live="polite"
               data-template-affected-one="<spring:message code='rental.form.affected.one' htmlEscape='true'/>"
               data-template-affected-many="<spring:message code='rental.form.affected.many' htmlEscape='true'/>"
               data-template-none="<spring:message code='rental.form.noAffected' htmlEscape='true'/>"
               data-template-error="<spring:message code='rental.form.quoteError' htmlEscape='true'/>"><spring:message code="rental.form.priceHelp"/></p>

            <dl class="price-summary" id="rental-quote" hidden>
                <dt><spring:message code="rental.price"/></dt>
                <dd data-price></dd>
                <dt data-uses-label data-template="<spring:message code='rental.usesChargeDetail' htmlEscape='true'/>"></dt>
                <dd data-uses-charge></dd>
                <dt><spring:message code="rental.deposit"/></dt>
                <dd data-deposit></dd>
                <dt class="price-summary__total"><spring:message code="rental.total"/></dt>
                <dd class="price-summary__total" data-total></dd>
            </dl>
        </section>

        <div class="actions actions--right form-actions-bar">
            <a class="btn" href="<c:url value='/rentals'/>"><spring:message code="common.cancel"/></a>
            <button type="submit" class="btn btn-primary" id="rental-submit"><spring:message code="rental.create"/></button>
        </div>
    </form>

    <script src="<c:url value='/resources/scripts/rentals/form.js'/>"></script>
</t:layout>
