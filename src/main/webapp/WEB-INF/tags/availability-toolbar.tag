<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="active" required="true" %>
<%@ attribute name="instant" required="false" type="java.time.LocalDateTime" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>

<%-- Mantiene la fecha/hora consultada al cambiar de pestaña --%>
<c:if test="${not empty instant}">
    <c:set var="instantQuery" value="?date=${instant.toLocalDate()}&time=${instant.toLocalTime()}"/>
</c:if>

<div class="toolbar">
    <nav class="tabs" aria-label="<spring:message code='nav.availability'/>">
        <a class="tab ${active == 'facilities' ? 'tab-active' : ''}"
           ${active == 'facilities' ? 'aria-current="page"' : ''}
           href="<c:url value='/availability/facilities'/>${instantQuery}">
            <spring:message code="availability.tab.facilities"/></a>
        <a class="tab ${active == 'teams' ? 'tab-active' : ''}"
           ${active == 'teams' ? 'aria-current="page"' : ''}
           href="<c:url value='/availability/teams'/>${instantQuery}">
            <spring:message code="availability.tab.teams"/></a>
    </nav>

    <form method="get" class="filter">
        <label class="filter-field"><spring:message code="availability.date"/>
            <input type="date" name="date" value="${empty instant ? '' : instant.toLocalDate()}" required></label>
        <label class="filter-field"><spring:message code="availability.time"/>
            <input type="time" name="time" value="${empty instant ? '' : instant.toLocalTime()}" required></label>
        <button type="submit" class="btn btn-primary"><spring:message code="availability.query"/></button>
        <button type="button" class="btn" data-availability-now>
            <i class="fa-solid fa-clock" aria-hidden="true"></i>
            <spring:message code="availability.now"/>
        </button>
    </form>
</div>

<t:modal id="employee-detail-modal" titleKey="availability.detail.title">
    <jsp:attribute name="actions">
        <button type="button" class="btn" data-modal-close><spring:message code="common.close"/></button>
    </jsp:attribute>
    <jsp:body>
        <div class="detail-card" data-employee-detail-body></div>
    </jsp:body>
</t:modal>

<script src="<c:url value='/resources/scripts/modal.js'/>"></script>
<script src="<c:url value='/resources/scripts/availability.js'/>"></script>

<c:if test="${not empty instant}">
    <c:set var="instantLabel"><t:datetime-label value="${instant}"/></c:set>
    <p class="instant-summary">
        <spring:message code="availability.showing" arguments="${instantLabel}" argumentSeparator="|"/>
    </p>
</c:if>
