<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<%--
    Reservas del socio. Arriba, si está penalizado, hasta cuándo no puede cancelar; luego sus próximas reservas como tarjetas, cada una
    con su botón para cancelarla, y al lado las normas con cuántas cancelaciones lleva; debajo, las instalaciones que se pueden reservar, cada una con su
    botón para reservarla.

    Modelo esperado:
      form          BookingFormData          facilities() (las que se reservan), passes() (usos que le quedan por
                                             tipo), facilityTypeCounts() (instalaciones de cada tipo, para los filtros)
      cancellations CancellationStatus       cancelaciones que le cuentan y, si está penalizado, hasta cuándo
      upcoming      List<ClientBookingDto>   reservas que no han terminado (activas y canceladas), de la más cercana
                                             a la más lejana
      now           LocalDateTime            momento actual, para marcar la reserva en curso y saber si se puede
                                             cancelar y con devolución
      mensajeOk     String                   aviso de reserva hecha o cancelada (flash)
      mensajeError  String                   por qué no se ha podido cancelar (flash)

    Peticiones:
      GET  /my-bookings/new?facilityId=   formulario para reservar esa instalación
      POST /my-bookings/{id}/cancel       cancelar una reserva (mine.js pide confirmación antes)
--%>
<t:layout titleKey="booking.page.title" wide="true">
    <c:if test="${not empty mensajeOk}">
        <t:alert tipo="ok" mensaje="${mensajeOk}" toast="true"/>
    </c:if>
    <c:if test="${not empty mensajeError}">
        <t:alert tipo="error" mensaje="${mensajeError}" toast="true"/>
    </c:if>

    <div class="page-header">
        <h1><spring:message code="booking.page.title"/></h1>
        <div class="actions">
            <a class="btn" href="<c:url value='/passes/new'/>"><spring:message code="booking.wallet.buy"/></a>
            <a class="btn btn-primary" href="#booking-facilities">
                <i class="fa-solid fa-plus" aria-hidden="true"></i> <spring:message code="booking.new.cta"/>
            </a>
        </div>
    </div>
    <t:booking-blocked status="${cancellations}"/>

    <div class="booking-overview">
        <%-- Cabecera en su propia fila: así las tarjetas y las normas empiezan a la misma altura --%>
        <div class="booking-upcoming__header">
        <h2 id="booking-upcoming-title" class="section-title">
            <spring:message code="booking.upcoming.title"/>
            <%-- Solo cuentan las que siguen en pie; las canceladas se ven, pero no suman --%>
            <c:set var="activeCount" value="0"/>
            <c:forEach var="b" items="${upcoming}">
                <c:if test="${b.status() != 'CANCELLED'}"><c:set var="activeCount" value="${activeCount + 1}"/></c:if>
            </c:forEach>
            <span class="chip">${activeCount}</span>
        </h2>
        <%-- Cuántas cancelaciones lleva, junto a las reservas que puede cancelar --%>
        <c:if test="${not cancellations.isBlocked()}">
            <p class="booking-upcoming__count${cancellations.recentCancellations() + 1 >= cancellations.limit() ? ' is-warning' : ''}">
                <spring:message code="booking.policy.count" arguments="${cancellations.recentCancellations()};${cancellations.limit()};${cancellations.windowDays()}" argumentSeparator=";"/>
            </p>
        </c:if>
        </div>
        <%-- Próximas reservas --%>
        <section id="my-bookings" class="booking-upcoming" aria-labelledby="booking-upcoming-title">
            <c:choose>
                <c:when test="${empty upcoming}">
                    <div class="card empty-state booking-upcoming__empty">
                        <i class="fa-regular fa-calendar" aria-hidden="true"></i>
                        <p><spring:message code="booking.upcoming.empty"/></p>
                        <a class="btn btn-primary btn-sm" href="#booking-facilities"><spring:message code="booking.new.cta"/></a>
                    </div>
                </c:when>
                <c:otherwise>
                    <ul class="booking-tickets">
                        <c:forEach var="b" items="${upcoming}">
                            <c:choose>
                                <c:when test="${b.status() == 'CANCELLED'}"><c:set var="state" value="CANCELLED"/></c:when>
                                <c:when test="${b.isCancelRequested()}"><c:set var="state" value="CANCEL_REQUESTED"/></c:when>
                                <c:when test="${b.isOngoing(now)}"><c:set var="state" value="ONGOING"/></c:when>
                                <c:otherwise><c:set var="state" value="ACTIVE"/></c:otherwise>
                            </c:choose>
                            <li class="card booking-ticket booking-ticket--${state}">
                                <div class="booking-ticket__main">
                                    <span class="booking-ticket__date">
                                        <t:date-pattern value="${b.start()}" pattern="EEE"/>
                                        <strong>${b.start().dayOfMonth}</strong>
                                        <t:date-pattern value="${b.start()}" pattern="MMM"/>
                                    </span>
                                    <span class="booking-ticket__body">
                                        <span class="booking-ticket__head">
                                            <span class="booking-ticket__name"><c:out value="${b.facilityName()}"/></span>
                                            <c:choose>
                                                <c:when test="${state == 'ONGOING'}"><c:set var="badge" value="IN_PROGRESS"/></c:when>
                                                <c:when test="${state == 'CANCEL_REQUESTED'}"><c:set var="badge" value="PENDING"/></c:when>
                                                <c:otherwise><c:set var="badge" value="${state}"/></c:otherwise>
                                            </c:choose>
                                            <span class="badge badge-${badge} booking-ticket__state"><spring:message code="booking.status.${state}"/></span>
                                        </span>
                                        <span class="booking-ticket__when">
                                            ${b.start().toLocalTime()} – ${b.end().toLocalTime()}
                                            <span class="booking-ticket__usage">· <spring:message code="booking.usage.${b.usage()}"/></span>
                                        </span>
                                        <c:if test="${not empty b.groupMembers() or not empty b.bookedBy()}">
                                            <span class="booking-ticket__group">
                                                <c:if test="${not empty b.groupMembers()}">
                                                    <c:set var="members"><c:forEach var="member" items="${b.groupMembers()}" varStatus="loop">${member}${loop.last ? '' : ', '}</c:forEach></c:set>
                                                    <spring:message code="booking.list.with" arguments="${members}" argumentSeparator=";"/>
                                                </c:if>
                                                <c:if test="${not empty b.bookedBy()}">
                                                    <c:if test="${not empty b.groupMembers()}"> · </c:if>
                                                    <spring:message code="booking.list.bookedBy" arguments="${b.bookedBy()}" argumentSeparator=";"/>
                                                </c:if>
                                            </span>
                                        </c:if>
                                        <%-- Compañeros que han pedido cancelar: si cancela él también, puede cancelarse la de todos --%>
                                        <c:if test="${state != 'CANCELLED' and not empty b.cancelRequestedBy()}">
                                            <c:set var="requesters"><c:forEach var="member" items="${b.cancelRequestedBy()}" varStatus="loop">${member}${loop.last ? '' : ', '}</c:forEach></c:set>
                                            <span class="booking-ticket__requested">
                                                <spring:message code="${b.cancelRequestedBy().size() == 1 ? 'booking.list.cancelRequestedBy.one' : 'booking.list.cancelRequestedBy.many'}" arguments="${requesters}" argumentSeparator=";"/>
                                            </span>
                                        </c:if>
                                    </span>
                                </div>

                                <%-- Pie: por qué se canceló, o hasta cuándo se puede cancelar y el botón --%>
                                <c:choose>
                                    <c:when test="${state == 'CANCELLED' and not empty b.cancelledByCourse()}">
                                        <p class="booking-ticket__note booking-ticket__note--danger"><spring:message code="booking.cancelledByCourse" arguments="${b.cancelledByCourse()};${cancellations.extraUses()}" argumentSeparator=";"/></p>
                                    </c:when>
                                    <c:when test="${state == 'CANCELLED' and not empty b.clubReason()}">
                                        <p class="booking-ticket__note booking-ticket__note--danger"><spring:message code="booking.cancelledByClub.${b.clubReason()}" arguments="${cancellations.extraUses()}"/></p>
                                    </c:when>
                                    <c:when test="${state == 'CANCELLED' and b.cancelledByRental()}">
                                        <p class="booking-ticket__note booking-ticket__note--danger"><spring:message code="booking.cancelledByRental"/></p>
                                    </c:when>
                                    <c:when test="${state == 'CANCELLED' and b.cancelledByClient()}">
                                        <p class="booking-ticket__note"><spring:message code="${b.passRefunded() ? 'booking.cancelledByYou.refund' : 'booking.cancelledByYou.noRefund'}" arguments="${cancellations.refundHours()}"/></p>
                                    </c:when>
                                    <c:when test="${state == 'CANCEL_REQUESTED'}">
                                        <p class="booking-ticket__note booking-ticket__note--warning"><spring:message code="booking.cancelRequested"/></p>
                                    </c:when>
                                    <%-- Penalizado: podría cancelarla por plazo, pero no se le deja --%>
                                    <c:when test="${b.canBeCancelled(now, cancellations.policy()) and cancellations.isBlocked()}">
                                        <c:set var="blockedUntil"><t:date-pattern value="${cancellations.blockedUntil()}" pattern="EEE d MMM, HH:mm"/></c:set>
                                        <p class="booking-ticket__note"><spring:message code="booking.cancel.blockedNote" arguments="${blockedUntil}" argumentSeparator=";"/></p>
                                    </c:when>
                                    <c:when test="${b.canBeCancelled(now, cancellations.policy())}">
                                        <div class="booking-ticket__footer">
                                            <span class="booking-ticket__note">
                                                <c:choose>
                                                    <c:when test="${b.refundsIfCancelled(now, cancellations.policy())}">
                                                        <c:set var="refundUntil"><t:date-pattern value="${b.refundDeadline(cancellations.policy())}" pattern="EEE d MMM, HH:mm"/></c:set>
                                                        <spring:message code="booking.cancel.refundUntil" arguments="${refundUntil}" argumentSeparator=";"/>
                                                    </c:when>
                                                    <c:otherwise>
                                                        <spring:message code="booking.cancel.noRefundNow" arguments="${cancellations.refundHours()}"/>
                                                    </c:otherwise>
                                                </c:choose>
                                            </span>
                                            <%-- Texto de la confirmación: devolución, qué pasa con el grupo (solo si cambia algo) y si con esta se le penaliza --%>
                                            <c:set var="when"><t:datetime-label value="${b.start()}"/></c:set>
                                            <c:set var="confirmMsg"><c:choose><c:when test="${b.refundsIfCancelled(now, cancellations.policy())}"><spring:message code="booking.cancel.confirm.refund" arguments="${b.facilityName()};${when}" argumentSeparator=";"/></c:when><c:otherwise><spring:message code="booking.cancel.confirm.noRefund" arguments="${b.facilityName()};${when};${cancellations.refundHours()}" argumentSeparator=";"/></c:otherwise></c:choose><c:if test="${b.cancelWouldBeRequest()}"> <spring:message code="booking.cancel.confirm.request"/></c:if><c:if test="${b.cancelWouldCancelGroup()}"> <spring:message code="booking.cancel.confirm.lastMember"/></c:if><c:if test="${cancellations.recentCancellations() + 1 >= cancellations.limit()}"> <spring:message code="booking.cancel.confirm.lastChance" arguments="${cancellations.limit()};${cancellations.windowDays()};${cancellations.penaltyDays()}" argumentSeparator=";"/></c:if></c:set>
                                            <form method="post" action="<c:url value='/my-bookings/${b.id()}/cancel'/>"
                                                  data-cancel-form data-confirm="<c:out value='${confirmMsg}'/>">
                                                <button type="submit" class="booking-ticket__cancel">
                                                    <spring:message code="booking.cancel"/>
                                                </button>
                                            </form>
                                        </div>
                                    </c:when>
                                    <c:when test="${state == 'ONGOING'}">
                                        <p class="booking-ticket__note"><spring:message code="booking.cancel.started"/></p>
                                    </c:when>
                                    <c:otherwise>
                                        <p class="booking-ticket__note"><spring:message code="booking.cancel.closed" arguments="${cancellations.noticeHours()}"/></p>
                                    </c:otherwise>
                                </c:choose>
                            </li>
                        </c:forEach>
                    </ul>
                </c:otherwise>
            </c:choose>
        </section>

        <%-- Normas de reserva y cancelación, siempre a la vista --%>
        <aside class="booking-rules" aria-labelledby="booking-rules-title">
            <h2 id="booking-rules-title" class="booking-rules__title"><spring:message code="booking.rules.title"/></h2>
            <dl>
                <dt><spring:message code="booking.rules.book"/></dt>
                <dd><spring:message code="booking.rules.duration"/></dd>
                <dd><spring:message code="booking.rules.ahead"/></dd>
                <dd><spring:message code="booking.rules.limit"/></dd>
                <dt><spring:message code="booking.rules.cancel"/></dt>
                <dd><spring:message code="booking.policy.notice" arguments="${cancellations.noticeHours()}"/></dd>
                <dd><spring:message code="booking.policy.refund" arguments="${cancellations.refundHours()}"/></dd>
                <dd><spring:message code="booking.policy.penalty" arguments="${cancellations.limit()};${cancellations.windowDays()};${cancellations.penaltyDays()}" argumentSeparator=";"/></dd>
            </dl>
        </aside>

    </div>

    <%-- Instalaciones que se pueden reservar. Filtro por tipo y búsqueda por nombre en bookings/mine.js; sin
         JavaScript se ven todas --%>
    <section id="booking-facilities" class="booking-section" aria-labelledby="booking-facilities-title">
        <h2 id="booking-facilities-title" class="section-title"><spring:message code="booking.facilities.title"/></h2>
        <p class="muted booking-section__subtitle"><spring:message code="booking.facilities.subtitle"/></p>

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

    <t:modal id="confirm-modal" titleKey="modal.confirm.title">
        <jsp:attribute name="actions">
            <button type="submit" class="btn" value="cancel" autofocus><spring:message code="booking.cancel.keep"/></button>
            <button type="submit" class="btn btn-danger" value="accept"><spring:message code="booking.cancel.button"/></button>
        </jsp:attribute>
        <jsp:body>
            <p data-modal-message></p>
        </jsp:body>
    </t:modal>

    <script src="<c:url value='/resources/scripts/modal.js'/>"></script>
    <script src="<c:url value='/resources/scripts/bookings/mine.js'/>"></script>
</t:layout>
