<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>

<%@ attribute name="timeline" required="true" type="giis.ips.domain.model.facility.timeline.FacilityTimeline" %>
<%@ attribute name="today" required="true" type="java.time.LocalDate" %>
<%@ attribute name="now" required="true" type="java.time.LocalTime" %>
<%@ attribute name="kinds" required="true" type="java.util.List" %>

<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>

<%--
    Calendario semanal: una columna por día y las horas en vertical. Cada franja se coloca sola según su hora;
    lo que coincide en el tiempo se reparte en columnas. No sabe de dónde viene cada franja (cursos, reservas...):
    solo pinta las del modelo, con el color de su tipo (clase slot-kind--<TIPO>).
--%>
<c:set var="nowOffset" value="${timeline.offsetMin(now)}"/>

<div class="week-cal" style="--span: ${timeline.spanMin()}">
    <div class="week-cal__scroll">
        <div class="week-cal__grid">
            <div class="week-cal__corner" aria-hidden="true"></div>
            <c:forEach var="day" items="${timeline.days()}">
                <div class="week-cal__head${day.date() == today ? ' is-today' : ''}${day.open() ? '' : ' is-closed'}">
                    <span class="week-cal__dayname"><spring:message code="day.${day.date().dayOfWeek}"/></span>
                    <span class="week-cal__daynum">${day.date().dayOfMonth}</span>
                </div>
            </c:forEach>

            <div class="week-cal__axis" aria-hidden="true">
                <c:forEach var="hour" items="${timeline.hours()}" varStatus="loop">
                    <span class="week-cal__hour" style="--top: ${loop.index * 60}">${hour}</span>
                </c:forEach>
            </div>

            <c:forEach var="day" items="${timeline.days()}">
                <div class="week-cal__col${day.date() == today ? ' is-today' : ''}${day.open() ? '' : ' is-closed'}">
                    <c:if test="${not day.open()}">
                        <span class="week-cal__closed"><spring:message code="facility.timeline.closed"/></span>
                    </c:if>

                    <c:forEach var="placed" items="${day.slots()}">
                        <c:set var="slot" value="${placed.slot()}"/>
                        <spring:message code="facility.timeline.kind.${slot.kind()}" var="kindLabel"/>
                        <article class="week-cal__slot slot-kind--${slot.kind()}"
                                 style="--top: ${placed.offsetMin()}; --len: ${placed.lengthMin()}; --lane: ${placed.lane()}; --lanes: ${placed.lanes()}"
                                 title="<c:out value='${slot.title()}'/> &middot; ${slot.start()} &ndash; ${slot.end()}<c:if test='${not empty slot.tooltip()}'> &middot; <c:out value='${slot.tooltip()}'/></c:if>">
                            <span class="visually-hidden">${kindLabel}:</span>
                            <strong class="week-cal__title"><c:out value="${slot.title()}"/></strong>
                            <span class="week-cal__time">${slot.start()} &ndash; ${slot.end()}</span>
                            <c:if test="${not empty slot.detail()}">
                                <span class="week-cal__meta"><c:out value="${slot.detail()}"/></span>
                            </c:if>
                            <c:choose>
                                <c:when test="${slot.occupancy() == null}">
                                    <span class="week-cal__meta"><spring:message code="facility.timeline.seats" arguments="${slot.seats()}"/></span>
                                </c:when>
                                <c:when test="${not empty slot.occupancy()}">
                                    <span class="week-cal__meta"><c:out value="${slot.occupancy()}"/></span>
                                </c:when>
                            </c:choose>
                        </article>
                    </c:forEach>

                    <c:if test="${day.date() == today and nowOffset >= 0}">
                        <div class="week-cal__now" style="--top: ${nowOffset}" role="img"
                             aria-label="<spring:message code='facility.timeline.now'/> ${now.withSecond(0).withNano(0)}"></div>
                    </c:if>
                </div>
            </c:forEach>
        </div>
    </div>

    <c:if test="${timeline.isEmpty()}">
        <p class="week-cal__empty"><spring:message code="facility.timeline.empty"/></p>
    </c:if>

    <ul class="week-cal__legend" aria-label="<spring:message code='facility.timeline.legend'/>">
        <c:forEach var="kind" items="${kinds}">
            <li class="slot-kind--${kind}">
                <span class="week-cal__swatch" aria-hidden="true"></span>
                <spring:message code="facility.timeline.kind.${kind}"/>
            </li>
        </c:forEach>
    </ul>
</div>
