<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>

<%--
    Reservas del socio: formulario para reservar una instalación y panel con sus reservas, incluidas las
    canceladas por un curso y su motivo.

    Modelo esperado:
      form        BookingFormData          facilities(), partners() (otros socios activos), passes() (usos que le quedan por tipo)
      facility    FacilityDto              instalación elegida, o null si aún no se ha elegido
      date        LocalDate                día elegido (hoy por defecto)
      slots       List<AvailableSlotDto>   horas libres de la instalación ese día (solo si hay instalación);
                                           freePlaces() = plazas libres en las de uso individual
      time        LocalTime                hora elegida, al volver con error
      partners    List<PartnerDto>         resto del grupo, añadido por DNI (se envía oculto con el formulario)
      nif         String                   DNI escrito, si no se ha podido añadir
      partnerError    String               por qué no se ha podido añadir ese DNI
      ownProblems     List<String>         requisitos que no cumple el socio que reserva
      partnerProblems Map<String, List<String>>  requisitos que no cumple cada miembro del grupo, por DNI
      bookings    List<ClientBookingDto>   reservas del socio, de la más reciente a la más antigua
      today       LocalDate                fecha de hoy
      now         LocalDateTime            momento actual, para marcar las reservas ya pasadas
      error       String                   motivo por el que no se ha podido reservar
      mensajeOk   String                   aviso de reserva hecha (flash)

    Peticiones:
      GET  /my-bookings?facilityId=&date=   elegir instalación y día (se recalculan las horas libres)
      POST /my-bookings                     reservar: facilityId, date, time, partnerNifs
      POST /my-bookings/partners            añadir (nif) o quitar (remove) a un miembro del grupo
--%>
<t:layout titleKey="booking.page.title" wide="true">
    <c:if test="${not empty mensajeOk}">
        <t:alert tipo="ok" mensaje="${mensajeOk}" toast="true"/>
    </c:if>

    <div class="page-header">
        <h1><spring:message code="booking.page.title"/></h1>
    </div>

    <div class="absence-layout">
        <%-- Nueva reserva --%>
        <section id="new-booking" class="card booking-form">
            <h2 class="section-title section-title--card"><spring:message code="booking.new.title"/></h2>
            <p class="muted absence-form__help"><spring:message code="booking.new.help"/></p>

            <%-- Bonos sin usar por tipo de instalación --%>
            <h3 class="booking-form__label"><spring:message code="booking.passes"/></h3>
            <c:choose>
                <c:when test="${empty form.passes()}">
                    <p class="muted booking-form__empty"><spring:message code="booking.passes.none"/></p>
                </c:when>
                <c:otherwise>
                    <ul class="booking-passes">
                        <c:forEach var="entry" items="${form.passes()}">
                            <li class="booking-pass">
                                <i class="fa-solid fa-ticket" aria-hidden="true"></i>
                                <span>
                                    <strong><spring:message code="facility.${entry.key}" text="${entry.key}"/></strong>
                                    <small><spring:message code="booking.passes.count" arguments="${entry.value}"/></small>
                                </span>
                            </li>
                        </c:forEach>
                    </ul>
                </c:otherwise>
            </c:choose>

            <%-- Al cambiar instalación o día se vuelve a pedir la página con las horas libres --%>
            <form method="get" action="<c:url value='/my-bookings'/>#new-booking" class="form-row booking-form__where">
                <label class="form-field">
                    <spring:message code="booking.facility"/>
                    <select name="facilityId" required onchange="this.form.submit()">
                        <option value="" disabled ${empty facility ? 'selected' : ''}><spring:message code="booking.chooseFacility"/></option>
                        <c:forEach var="f" items="${form.facilities()}">
                            <option value="${f.id()}" ${facility.id() == f.id() ? 'selected' : ''}>
                                <c:out value="${f.name()}"/> · <spring:message code="booking.usage.${f.type().bookType()}"/>
                            </option>
                        </c:forEach>
                    </select>
                </label>
                <label class="form-field">
                    <spring:message code="booking.date"/>
                    <input type="date" name="date" required min="${today}" value="${date}" onchange="this.form.submit()">
                </label>
                <noscript>
                    <button type="submit" class="btn"><spring:message code="booking.showSlots"/></button>
                </noscript>
            </form>

            <c:choose>
                <c:when test="${empty facility}">
                    <p class="empty-state booking-form__hint">
                        <i class="fa-regular fa-hand-pointer empty-state__icon empty-state__icon--muted" aria-hidden="true"></i>
                        <spring:message code="booking.chooseFacilityHint"/>
                    </p>
                    <c:if test="${not empty error}"><t:alert tipo="error" mensaje="${error}"/></c:if>
                </c:when>
                <c:otherwise>
                    <form method="post" action="<c:url value='/my-bookings'/>#new-booking">
                        <input type="hidden" name="facilityId" value="${facility.id()}">
                        <input type="hidden" name="date" value="${date}">

                        <fieldset class="booking-form__fieldset">
                            <legend class="booking-form__label"><spring:message code="booking.time"/></legend>
                            <c:choose>
                                <c:when test="${empty slots}">
                                    <p class="muted booking-form__empty"><spring:message code="booking.noSlots"/></p>
                                </c:when>
                                <c:otherwise>
                                    <div class="booking-times">
                                        <c:forEach var="slot" items="${slots}">
                                            <label class="booking-option booking-option--time">
                                                <input type="radio" name="time" value="${slot.start()}" required
                                                    ${time == slot.start() ? 'checked' : ''}>
                                                <span>${slot.start()}</span>
                                                <c:if test="${slot.freePlaces() != null}">
                                                    <small class="muted"><spring:message code="booking.slot.freePlaces" arguments="${slot.freePlaces()}"/></small>
                                                </c:if>
                                            </label>
                                        </c:forEach>
                                    </div>
                                </c:otherwise>
                            </c:choose>
                        </fieldset>

                        <c:if test="${facility.type().bookType() == 'COLLECTIVE'}">
                            <fieldset class="booking-form__fieldset">
                                <legend class="booking-form__label"><spring:message code="booking.partners"/></legend>
                                <p class="muted booking-form__note"><spring:message code="booking.partners.help"/></p>
                                <p class="muted booking-form__note">
                                    <spring:message code="booking.groupSize" argumentSeparator=";"
                                        arguments="${facility.effectiveMinCapacity()};${facility.capacity()}"/>
                                </p>

                                <%-- "Añadir" y "Quitar" vuelven a pintar la página con el grupo cambiado; no reservan --%>
                                <c:url var="partnersUrl" value="/my-bookings/partners"/>
                                <div class="booking-partner-add">
                                    <label class="form-field">
                                        <spring:message code="booking.partners.nif"/>
                                        <input type="text" name="nif" maxlength="16" autocomplete="off"
                                               value="<c:out value='${nif}'/>" ${not empty partnerError ? 'aria-invalid="true"' : ''}>
                                    </label>
                                    <button type="submit" class="btn" formaction="${partnersUrl}#new-booking" formnovalidate>
                                        <i class="fa-solid fa-user-plus" aria-hidden="true"></i>
                                        <spring:message code="booking.partners.add"/>
                                    </button>
                                </div>
                                <c:if test="${not empty partnerError}">
                                    <p class="field-error" role="alert">
                                        <i class="fa-solid fa-circle-exclamation" aria-hidden="true"></i>
                                        <span><c:out value="${partnerError}"/></span>
                                    </p>
                                </c:if>

                                <c:choose>
                                    <c:when test="${empty partners}">
                                        <p class="muted booking-form__empty"><spring:message code="booking.partners.empty"/></p>
                                    </c:when>
                                    <c:otherwise>
                                        <spring:message code="booking.partners.remove" var="txtRemove"/>
                                        <ul class="booking-partner-list">
                                            <c:forEach var="p" items="${partners}">
                                                <c:set var="problems" value="${partnerProblems[p.nif()]}"/>
                                                <li class="booking-partner${empty problems ? '' : ' is-invalid'}">
                                                    <input type="hidden" name="partnerNifs" value="<c:out value='${p.nif()}'/>">
                                                    <i class="fa-solid ${empty problems ? 'fa-circle-user' : 'fa-circle-exclamation'} booking-partner__icon" aria-hidden="true"></i>
                                                    <div class="booking-partner__main">
                                                        <strong><c:out value="${p.isKnown() ? p.name() : p.nif()}"/></strong>
                                                        <small><spring:message code="booking.partners.nifLabel" arguments="${p.nif()}" argumentSeparator=";"/></small>
                                                        <c:forEach var="problem" items="${problems}">
                                                            <span class="booking-partner__problem"><c:out value="${problem}"/></span>
                                                        </c:forEach>
                                                    </div>
                                                    <button type="submit" class="btn-icon btn-icon--danger" name="remove"
                                                            value="<c:out value='${p.nif()}'/>" formaction="${partnersUrl}#new-booking" formnovalidate
                                                            aria-label="${txtRemove}" title="${txtRemove}">
                                                        <i class="fa-solid fa-xmark" aria-hidden="true"></i>
                                                    </button>
                                                </li>
                                            </c:forEach>
                                        </ul>
                                    </c:otherwise>
                                </c:choose>
                            </fieldset>
                        </c:if>

                        <c:if test="${not empty error or not empty ownProblems}">
                            <div class="alert error booking-errors" role="alert">
                                <div>
                                    <c:if test="${not empty error}"><p><c:out value="${error}"/></p></c:if>
                                    <c:if test="${not empty ownProblems}">
                                        <ul>
                                            <c:forEach var="problem" items="${ownProblems}">
                                                <li><c:out value="${problem}"/></li>
                                            </c:forEach>
                                        </ul>
                                    </c:if>
                                </div>
                            </div>
                        </c:if>

                        <div class="actions absence-actions">
                            <button type="submit" class="btn btn-primary" ${empty slots ? 'disabled' : ''}>
                                <spring:message code="booking.submit"/>
                            </button>
                        </div>
                    </form>
                </c:otherwise>
            </c:choose>
        </section>

        <%-- Mis reservas --%>
        <section id="my-bookings" class="card request-list-card">
            <header class="request-list-card__header">
                <h2 class="section-title section-title--card"><spring:message code="booking.list.title"/></h2>
            </header>
            <c:choose>
                <c:when test="${empty bookings}">
                    <p class="empty-state">
                        <i class="fa-regular fa-calendar empty-state__icon empty-state__icon--muted" aria-hidden="true"></i>
                        <spring:message code="booking.list.empty"/>
                    </p>
                </c:when>
                <c:otherwise>
                    <ul class="request-items">
                        <c:forEach var="b" items="${bookings}">
                            <c:choose>
                                <c:when test="${b.status() == 'CANCELLED'}"><c:set var="state" value="CANCELLED"/></c:when>
                                <c:when test="${b.isOngoing(now)}"><c:set var="state" value="ONGOING"/></c:when>
                                <c:when test="${b.isPast(now)}"><c:set var="state" value="PAST"/></c:when>
                                <c:otherwise><c:set var="state" value="ACTIVE"/></c:otherwise>
                            </c:choose>
                            <li class="request-item request-item--${state}">
                                <div class="request-item__main">
                                    <span class="request-item__title">
                                        <c:out value="${b.facilityName()}"/>
                                        <span class="request-item__dates">
                                            <t:date-label value="${b.start()}"/> · ${b.start().toLocalTime()} – ${b.end().toLocalTime()}
                                        </span>
                                    </span>
                                    <span class="cell-secondary">
                                        <spring:message code="booking.usage.${b.usage()}"/>
                                        <c:if test="${not empty b.groupMembers()}">
                                            · <spring:message code="booking.list.with" arguments="${fn:join(b.groupMembers().toArray(), ', ')}" argumentSeparator=";"/>
                                        </c:if>
                                        <c:if test="${not empty b.bookedBy()}">
                                            · <spring:message code="booking.list.bookedBy" arguments="${b.bookedBy()}" argumentSeparator=";"/>
                                        </c:if>
                                    </span>
                                    <c:if test="${state == 'CANCELLED' and not empty b.cancelledByCourse()}">
                                        <span class="reason">
                                            <i class="fa-solid fa-graduation-cap" aria-hidden="true"></i>
                                            <spring:message code="booking.cancelledByCourse" arguments="${b.cancelledByCourse()}" argumentSeparator=";"/>
                                        </span>
                                    </c:if>
                                </div>
                                <div class="request-item__side">
                                    <span class="badge badge-${state == 'ONGOING' ? 'IN_PROGRESS' : state}">
                                        <spring:message code="booking.status.${state}"/>
                                    </span>
                                </div>
                            </li>
                        </c:forEach>
                    </ul>
                </c:otherwise>
            </c:choose>
        </section>
    </div>
</t:layout>
