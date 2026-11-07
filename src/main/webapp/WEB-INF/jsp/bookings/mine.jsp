<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<%--
    Reservas del socio: las instalaciones que se pueden reservar, cada una con su botón para reservarla, y sus
    próximas reservas como tarjetas, incluidas las que ha cancelado un curso, con el aviso.

    Modelo esperado:
      form        BookingFormData          facilities() (las que se reservan), passes() (usos que le quedan por tipo),
                                           facilityTypeCounts() (instalaciones de cada tipo, para los filtros)
      upcoming    List<ClientBookingDto>   reservas que no han terminado (activas y canceladas), de la más cercana
                                           a la más lejana
      now         LocalDateTime            momento actual, para marcar la reserva en curso
      mensajeOk   String                   aviso de reserva hecha (flash)

    Peticiones:
      GET  /my-bookings/new?facilityId=   formulario para reservar esa instalación
--%>
<t:layout titleKey="booking.page.title" wide="true">
    <c:if test="${not empty mensajeOk}">
        <t:alert tipo="ok" mensaje="${mensajeOk}" toast="true"/>
    </c:if>

    <div class="page-header">
        <h1><spring:message code="booking.page.title"/></h1>
        <div class="actions">
            <a class="btn" href="<c:url value='/passes/new'/>"><spring:message code="booking.wallet.buy"/></a>
        </div>
    </div>
    <p class="page-header__subtitle muted"><spring:message code="booking.page.subtitle"/></p>

    <%-- Instalaciones que se pueden reservar. Filtro por tipo y búsqueda por nombre en bookings/mine.js; sin
         JavaScript se ven todas --%>
    <section class="booking-section" aria-labelledby="booking-facilities-title">
        <h2 id="booking-facilities-title" class="section-title"><spring:message code="booking.facilities.title"/></h2>

        <div class="toolbar">
            <div class="filter-chips" role="group" aria-label="<spring:message code='booking.facility.filter'/>">
                <button type="button" class="filter-chip" data-facility-filter="ALL" aria-pressed="true">
                    <spring:message code="booking.facility.filterAll"/> <span>${form.facilities().size()}</span>
                </button>
                <c:forEach var="entry" items="${form.facilityTypeCounts()}">
                    <button type="button" class="filter-chip" data-facility-filter="${entry.key}" aria-pressed="false">
                        <spring:message code="facility.list.filter.${entry.key}" text="${entry.key}"/> <span>${entry.value}</span>
                    </button>
                </c:forEach>
            </div>
            <label class="filter-field">
                <span class="visually-hidden"><spring:message code="booking.facility.search"/></span>
                <input type="search" placeholder="<spring:message code='booking.facility.search'/>" autocomplete="off" data-facility-search>
            </label>
        </div>

        <div class="table-card">
            <table class="data-table">
                <thead>
                    <tr>
                        <th><spring:message code="booking.facility"/></th>
                        <th><spring:message code="booking.facility.usage"/></th>
                        <th><spring:message code="booking.facility.uses"/></th>
                        <th class="col-actions"><span class="visually-hidden"><spring:message code="booking.facility.book"/></span></th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="f" items="${form.facilities()}">
                        <c:url var="bookUrl" value="/my-bookings/new"><c:param name="facilityId" value="${f.id()}"/></c:url>
                        <c:set var="fUses" value="${form.passes()[f.type().name()]}"/>
                        <tr data-facility-row data-type="${f.type().name()}" data-name="<c:out value='${f.name()}'/>">
                            <td><a class="cell-primary row-link" href="${bookUrl}"><c:out value="${f.name()}"/></a></td>
                            <td>
                                <c:choose>
                                    <c:when test="${f.type().bookType() == 'COLLECTIVE'}">
                                        <spring:message code="booking.facility.group" arguments="${f.effectiveMinCapacity()};${f.capacity()}" argumentSeparator=";"/>
                                    </c:when>
                                    <c:otherwise>
                                        <spring:message code="booking.facility.individual" arguments="${f.capacity()}"/>
                                    </c:otherwise>
                                </c:choose>
                            </td>
                            <td>
                                <span class="booking-uses${empty fUses ? ' is-empty' : ''}">
                                    <spring:message code="${empty fUses ? 'booking.facility.noUses' : 'booking.passes.count'}" arguments="${fUses}"/>
                                </span>
                            </td>
                            <td class="col-actions"><a class="btn btn-sm" href="${bookUrl}"><spring:message code="booking.facility.book"/></a></td>
                        </tr>
                    </c:forEach>
                </tbody>
            </table>
            <p class="empty-state" data-facility-empty hidden><spring:message code="booking.facility.noMatch"/></p>
        </div>
    </section>

    <%-- Próximas reservas --%>
    <section id="my-bookings" class="booking-upcoming" aria-labelledby="booking-upcoming-title">
        <h2 id="booking-upcoming-title" class="section-title">
            <spring:message code="booking.upcoming.title"/>
            <span class="chip">${upcoming.size()}</span>
        </h2>
        <c:choose>
            <c:when test="${empty upcoming}">
                <p class="card empty-state">
                    <spring:message code="booking.upcoming.empty"/>
                </p>
            </c:when>
            <c:otherwise>
                <ul class="booking-tickets">
                    <c:forEach var="b" items="${upcoming}">
                        <c:choose>
                            <c:when test="${b.status() == 'CANCELLED'}"><c:set var="state" value="CANCELLED"/></c:when>
                            <c:when test="${b.isOngoing(now)}"><c:set var="state" value="ONGOING"/></c:when>
                            <c:otherwise><c:set var="state" value="ACTIVE"/></c:otherwise>
                        </c:choose>
                        <li class="card booking-ticket booking-ticket--${state}">
                            <span class="booking-ticket__date">
                                <t:date-pattern value="${b.start()}" pattern="EEE"/>
                                <strong>${b.start().dayOfMonth}</strong>
                                <t:date-pattern value="${b.start()}" pattern="MMM"/>
                            </span>
                            <span class="booking-ticket__body">
                                <span class="cell-primary"><c:out value="${b.facilityName()}"/></span>
                                <span>${b.start().toLocalTime()} – ${b.end().toLocalTime()}</span>
                                <span class="cell-secondary">
                                    <spring:message code="booking.usage.${b.usage()}"/>
                                    <c:if test="${not empty b.groupMembers()}">
                                        <c:set var="members"><c:forEach var="member" items="${b.groupMembers()}" varStatus="loop">${member}${loop.last ? '' : ', '}</c:forEach></c:set>
                                        · <spring:message code="booking.list.with" arguments="${members}" argumentSeparator=";"/>
                                    </c:if>
                                    <c:if test="${not empty b.bookedBy()}">
                                        · <spring:message code="booking.list.bookedBy" arguments="${b.bookedBy()}" argumentSeparator=";"/>
                                    </c:if>
                                </span>
                                <c:if test="${state == 'CANCELLED' and not empty b.cancelledByCourse()}">
                                    <span class="booking-ticket__reason"><spring:message code="booking.cancelledByCourse" arguments="${b.cancelledByCourse()}" argumentSeparator=";"/></span>
                                </c:if>
                            </span>
                            <span class="badge badge-${state == 'ONGOING' ? 'IN_PROGRESS' : state}">
                                <spring:message code="booking.status.${state}"/>
                            </span>
                        </li>
                    </c:forEach>
                </ul>
            </c:otherwise>
        </c:choose>

    </section>


    <script src="<c:url value='/resources/scripts/bookings/mine.js'/>"></script>
</t:layout>
