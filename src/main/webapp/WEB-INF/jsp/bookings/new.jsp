<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>

<%--
    Formulario para reservar una instalación: día y duración, hora libre y, en las de uso colectivo, los acompañantes,
    con la barra de reservar. Si falla la reserva, o al añadir o quitar acompañantes, se vuelve a esta vista con lo
    elegido.

    Modelo esperado:
      form        BookingFormData          passes() (usos que le quedan por tipo), days() (días del plazo de 72 h)
      facility    FacilityDto              instalación que se reserva
      date        LocalDate                día elegido (hoy por defecto)
      hours       int                      duración elegida: 1 o 2 horas
      slots       List<AvailableSlotDto>   horas a las que empieza una franja libre; freePlaces() = plazas libres
                                           en las de uso individual; overLimit() = no la puede reservar por el
                                           límite de horas cada 24 h
      time        LocalTime                hora elegida, al volver con error
      partners    List<PartnerDto>         resto del grupo, añadido por DNI (se envía oculto con el formulario)
      nif         String                   DNI escrito, si no se ha podido añadir
      partnerError    String               por qué no se ha podido añadir ese DNI
      ownProblems     List<MemberProblem>  requisitos que no cumple el socio que reserva
      partnerProblems Map<String, List<MemberProblem>>  requisitos que no cumple cada miembro del grupo, por DNI
                      (cada fallo se traduce con error.booking.<reason>.own o booking.problem.<reason> y sus args())
      today       LocalDate                fecha de hoy
      error       String                   motivo por el que no se ha podido reservar

    Peticiones:
      GET  /my-bookings/new?facilityId=&date=&hours=   cambiar día o duración (se recalculan las horas libres)
      POST /my-bookings                     reservar: facilityId, date, hours, time, partnerNifs
      POST /my-bookings/partners            añadir (nif) o quitar (remove) a un miembro del grupo
--%>
<t:layout titleKey="booking.new.title" wide="true">
    <c:set var="collective" value="${facility.type().bookType() == 'COLLECTIVE'}"/>
    <c:set var="uses" value="${form.passes()[facility.type().name()]}"/>

    <div class="page-header">
        <h1><c:out value="${facility.name()}"/></h1>
        <div class="actions">
            <a class="btn" href="<c:url value='/my-bookings'/>"><spring:message code="booking.back"/></a>
        </div>
    </div>
    <t:booking-blocked status="${form.cancellations()}"/>

    <%-- Día y duración se eligen con este formulario: al cambiar cualquiera se vuelve a pedir la página con las horas
         libres. Sus radios están en la tarjeta de fecha y hora, pero pertenecen a este formulario por su atributo form. --%>
    <form id="booking-where" method="get" action="<c:url value='/my-bookings/new'/>">
        <input type="hidden" name="facilityId" value="${facility.id()}">
        <noscript><button type="submit" class="btn"><spring:message code="booking.showSlots"/></button></noscript>
    </form>

    <c:url var="partnersUrl" value="/my-bookings/partners"/>
    <form method="post" action="<c:url value='/my-bookings'/>" class="booking-form">
        <input type="hidden" name="date" value="${date}">
        <input type="hidden" name="hours" value="${hours}">
        <input type="hidden" name="facilityId" value="${facility.id()}">

        <div class="booking-layout">
            <div class="booking-layout__main">
            <%-- En las individuales los fallos del socio van aquí; en las de grupo, junto a cada miembro --%>
            <c:if test="${not empty error}"><t:alert tipo="error" mensaje="${error}"/></c:if>
            <%-- Si falla algún miembro del grupo, un aviso general; el detalle va junto a cada uno --%>
            <c:if test="${not empty partnerProblems}">
                <spring:message code="error.booking.membersInvalid" var="membersInvalid"/>
                <t:alert tipo="error" mensaje="${membersInvalid}"/>
            </c:if>
            <c:if test="${not collective}">
                <c:forEach var="problem" items="${ownProblems}">
                    <spring:message code="error.booking.${problem.reason()}.own" arguments="${problem.args()}" var="ownProblem"/>
                    <t:alert tipo="error" mensaje="${ownProblem}"/>
                </c:forEach>
            </c:if>

            <section class="form-card" aria-labelledby="booking-when-title">
                <h2 id="booking-when-title" class="form-card__title"><spring:message code="booking.step.when"/></h2>

                <div class="booking-when">
                    <div class="booking-segmented" role="radiogroup" aria-label="<spring:message code='booking.date'/>">
                        <c:forEach var="d" items="${form.days()}">
                            <spring:message code="booking.day.closed" var="closedText"/>
                            <label title="${d.open() ? '' : closedText}">
                                <input type="radio" name="date" value="${d.date()}" form="booking-where" onchange="this.form.submit()"
                                       ${d.date() == date ? 'checked' : ''} ${d.open() ? '' : 'disabled'}>
                                <span>
                                    <c:choose>
                                        <c:when test="${d.date() == today}"><spring:message code="booking.day.today"/></c:when>
                                        <c:when test="${d.date() == today.plusDays(1)}"><spring:message code="booking.day.tomorrow"/></c:when>
                                        <c:otherwise><t:date-pattern value="${d.date()}" pattern="EEE d"/></c:otherwise>
                                    </c:choose>
                                </span>
                            </label>
                        </c:forEach>
                    </div>

                    <div class="booking-segmented" role="radiogroup" aria-label="<spring:message code='booking.duration'/>">
                        <c:forEach var="h" begin="1" end="2">
                            <label>
                                <input type="radio" name="hours" value="${h}" form="booking-where" onchange="this.form.submit()" ${hours == h ? 'checked' : ''}>
                                <span><spring:message code="booking.duration.hours" arguments="${h}"/></span>
                            </label>
                        </c:forEach>
                    </div>
                </div>

                <c:choose>
                    <c:when test="${empty slots}">
                        <p class="booking-note"><spring:message code="booking.noSlots"/></p>
                    </c:when>
                    <c:otherwise>
                        <div class="booking-slots" role="radiogroup" aria-labelledby="booking-when-title">
                            <c:forEach var="slot" items="${slots}">
                                <%-- Las suyas y las que superan su límite de horas se ven, pero no se pueden elegir --%>
                                <c:set var="selectable" value="${not slot.isMine() and not slot.overLimit()}"/>
                                <label class="booking-slot${slot.isMine() ? ' is-mine' : (slot.overLimit() ? ' is-blocked' : '')}">
                                    <input type="radio" name="time" value="${slot.start()}" required
                                           data-end="${slot.start().plusHours(hours)}"
                                           ${time == slot.start() and selectable ? 'checked' : ''} ${selectable ? '' : 'disabled'}>
                                    <span class="booking-slot__time">${slot.start()} – ${slot.isMine() ? slot.mineUntil() : slot.start().plusHours(hours)}</span>
                                    <c:choose>
                                        <c:when test="${slot.isMine()}">
                                            <span class="booking-slot__places"><spring:message code="booking.slot.mine"/></span>
                                        </c:when>
                                        <c:when test="${slot.overLimit()}">
                                            <span class="booking-slot__places"><spring:message code="booking.slot.overLimit"/></span>
                                        </c:when>
                                        <c:when test="${slot.freePlaces() != null}">
                                            <span class="booking-slot__places">
                                                <spring:message code="booking.slot.freePlaces" arguments="${[slot.freePlaces(), facility.capacity()]}"/>
                                            </span>
                                            <span class="booking-slot__bar" aria-hidden="true">
                                                <span style="width: ${(facility.capacity() - slot.freePlaces()) * 100 / facility.capacity()}%"></span>
                                            </span>
                                        </c:when>
                                    </c:choose>
                                </label>
                            </c:forEach>
                        </div>
                    </c:otherwise>
                </c:choose>
            </section>

            <%-- Acompañantes (solo en las de uso colectivo). "Añadir" y "Quitar" repintan la página; no reservan --%>
            <c:if test="${collective}">
                <c:set var="groupSize" value="${1 + fn:length(partners)}"/>
                <c:set var="groupOk" value="${groupSize >= facility.effectiveMinCapacity() and groupSize <= facility.capacity()}"/>
                <section class="form-card" aria-labelledby="booking-group-title">
                    <div class="booking-group__header">
                        <h2 id="booking-group-title" class="form-card__title"><spring:message code="booking.step.group"/></h2>
                        <span class="booking-group__count${groupOk ? '' : ' is-short'}">
                            <spring:message code="booking.group.count" argumentSeparator=";"
                                arguments="${groupSize};${facility.effectiveMinCapacity()};${facility.capacity()}"/>
                        </span>
                    </div>

                    <spring:message code="booking.partners.remove" var="txtRemove"/>
                    <ul class="booking-members">
                        <li class="booking-member${empty ownProblems ? '' : ' is-invalid'}">
                            <span class="booking-member__main">
                                <span class="cell-primary"><spring:message code="booking.group.you"/></span>
                                <c:forEach var="problem" items="${ownProblems}">
                                    <span class="booking-member__problem"><spring:message code="error.booking.${problem.reason()}.own" arguments="${problem.args()}"/></span>
                                </c:forEach>
                            </span>
                        </li>
                        <c:forEach var="p" items="${partners}">
                            <c:set var="problems" value="${partnerProblems[p.nif()]}"/>
                            <li class="booking-member${empty problems ? '' : ' is-invalid'}">
                                <input type="hidden" name="partnerNifs" value="<c:out value='${p.nif()}'/>">
                                <span class="booking-member__main">
                                    <span class="cell-primary"><c:out value="${p.isKnown() ? p.name() : p.nif()}"/></span>
                                    <span class="cell-secondary"><spring:message code="booking.partners.nifLabel" arguments="${p.nif()}" argumentSeparator=";"/></span>
                                    <c:forEach var="problem" items="${problems}">
                                        <span class="booking-member__problem"><spring:message code="booking.problem.${problem.reason()}" arguments="${problem.args()}"/></span>
                                    </c:forEach>
                                </span>
                                <button type="submit" class="booking-member__remove" name="remove"
                                        value="<c:out value='${p.nif()}'/>" formaction="${partnersUrl}" formnovalidate>
                                    ${txtRemove}
                                </button>
                            </li>
                        </c:forEach>
                    </ul>

                    <div class="booking-members__add">
                        <label class="form-field">
                            <span class="visually-hidden"><spring:message code="booking.partners.nif"/></span>
                            <input type="text" name="nif" maxlength="16" autocomplete="off"
                                   placeholder="<spring:message code='booking.partners.nif'/>"
                                   value="<c:out value='${nif}'/>" ${not empty partnerError ? 'aria-invalid="true"' : ''}>
                        </label>
                        <button type="submit" class="btn" formaction="${partnersUrl}" formnovalidate>
                            <spring:message code="booking.partners.add"/>
                        </button>
                    </div>
                    <c:if test="${not empty partnerError}">
                        <p class="field-error booking-members__error" role="alert">
                            <i class="fa-solid fa-circle-exclamation" aria-hidden="true"></i>
                            <span><c:out value="${partnerError}"/></span>
                        </p>
                    </c:if>
                </section>
            </c:if>
            </div>

            <%-- Lo que se va a reservar y el botón; la hora se rellena al elegirla (bookings/new.js) --%>
            <aside class="form-card booking-panel" aria-labelledby="booking-panel-title">
                <h2 id="booking-panel-title" class="form-card__title"><spring:message code="booking.panel.title"/></h2>
                <dl class="booking-panel__details">
                    <dt><spring:message code="booking.facility"/></dt>
                    <dd>
                        <c:out value="${facility.name()}"/>
                        <span class="cell-secondary">
                            <c:choose>
                                <c:when test="${collective}">
                                    <spring:message code="booking.facility.group" arguments="${facility.effectiveMinCapacity()};${facility.capacity()}" argumentSeparator=";"/>
                                </c:when>
                                <c:otherwise>
                                    <spring:message code="booking.facility.individual" arguments="${facility.capacity()}"/>
                                </c:otherwise>
                            </c:choose>
                        </span>
                    </dd>
                    <dt><spring:message code="booking.date"/></dt>
                    <dd class="booking-panel__day"><t:date-pattern value="${date}" pattern="EEEE d 'de' MMMM"/></dd>
                    <dt><spring:message code="booking.time"/></dt>
                    <dd data-summary-time>${empty time ? '—' : time.toString().concat(' – ').concat(time.plusHours(hours).toString())}</dd>
                    <dt><spring:message code="booking.duration"/></dt>
                    <dd><spring:message code="booking.duration.hours" arguments="${hours}"/></dd>
                    <dt><spring:message code="booking.panel.pass"/></dt>
                    <dd>
                        <c:choose>
                            <c:when test="${empty uses}"><span class="booking-uses is-empty"><spring:message code="booking.facility.noUses"/></span></c:when>
                            <c:when test="${collective}"><spring:message code="booking.panel.costGroup" arguments="${uses}"/></c:when>
                            <c:otherwise><spring:message code="booking.panel.cost" arguments="${uses}"/></c:otherwise>
                        </c:choose>
                    </dd>
                    <dt><spring:message code="booking.panel.limit"/></dt>
                    <dd><spring:message code="booking.panel.limitValue" arguments="${form.maxHoursPerDay()}"/></dd>
                </dl>
                <c:if test="${empty uses}">
                    <p class="booking-panel__warning">
                        <spring:message code="booking.panel.noPass"/>
                        <a href="<c:url value='/passes/new'/>"><spring:message code="booking.wallet.buy"/></a>
                    </p>
                </c:if>
                <button type="submit" class="btn btn-primary booking-panel__submit" ${empty slots or empty uses ? 'disabled' : ''}>
                    <spring:message code="booking.submit"/>
                </button>

                <%-- Lo que ya tiene reservado ese día, para no solaparse --%>
                <section class="booking-panel__day-list" aria-labelledby="booking-day-title">
                    <h3 id="booking-day-title" class="booking-panel__subtitle"><spring:message code="booking.dayBookings.title"/></h3>
                    <c:choose>
                        <c:when test="${empty form.dayBookings()}">
                            <p class="booking-note"><spring:message code="booking.dayBookings.empty"/></p>
                        </c:when>
                        <c:otherwise>
                            <ul class="booking-day-list__items">
                                <c:forEach var="b" items="${form.dayBookings()}">
                                    <li>
                                        <span class="booking-day-list__time">${b.start().toLocalTime()} – ${b.end().toLocalTime()}</span>
                                        <span><c:out value="${b.facilityName()}"/></span>
                                    </li>
                                </c:forEach>
                            </ul>
                        </c:otherwise>
                    </c:choose>
                </section>
            </aside>
        </div>
    </form>

    <script src="<c:url value='/resources/scripts/bookings/new.js'/>"></script>
</t:layout>
