<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="status" required="true" type="giis.ips.domain.model.booking.CancellationStatus" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%-- Subtítulo de la página para el socio penalizado por cancelar demasiadas reservas: hasta cuándo no puede
     cancelar y por qué (puede seguir reservando).
     Va justo después del page-header, como el subtítulo del resto de páginas. --%>
<c:if test="${status.isBlocked()}">
    <c:set var="until"><strong><t:date-pattern value="${status.blockedUntil()}" pattern="EEEE d MMM, HH:mm"/></strong></c:set>
    <p class="page-header__subtitle booking-blocked" role="status">
        <i class="fa-solid fa-lock" aria-hidden="true"></i>
        <spring:message code="booking.blocked.line" arguments="${until};${status.limit()};${status.windowDays()}" argumentSeparator=";"/>
    </p>
</c:if>
