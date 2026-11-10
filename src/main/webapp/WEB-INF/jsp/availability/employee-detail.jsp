<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>

<%-- Vuelve a la misma vista (equipos/instalaciones) y al mismo instante desde el que se llegó --%>
<c:url var="backUrl" value="/availability/${backView.path()}">
    <c:param name="date" value="${instant.toLocalDate()}"/>
    <c:param name="time" value="${instant.toLocalTime()}"/>
</c:url>

<t:layout titleKey="availability.detail.title">
    <div class="page-header">
        <h1><spring:message code="availability.detail.title"/></h1>
        <a class="btn" href="${backUrl}">
            <i class="fa-solid fa-chevron-left" aria-hidden="true"></i>
            <spring:message code="common.back"/>
        </a>
    </div>

    <section class="card detail-card">
        <header class="card-header card-header--person">
            <span class="avatar avatar--lg" aria-hidden="true"><c:out value="${fn:toUpperCase(fn:substring(employeeDetail.employee().name(), 0, 1))}${fn:toUpperCase(fn:substring(employeeDetail.employee().surname(), 0, 1))}"/></span>
            <h2 class="card-title">
                <c:out value="${employeeDetail.employee().name()} ${employeeDetail.employee().surname()}"/>
            </h2>
            <span class="badge badge-${employeeDetail.status()}">
                <spring:message code="availability.status.${employeeDetail.status()}"/>
            </span>
        </header>

        <dl class="detail-list">
            <dt><spring:message code="availability.instant"/></dt>
            <dd><t:datetime-label value="${instant}"/></dd>

            <dt><spring:message code="availability.team"/></dt>
            <dd>
                <c:choose>
                    <c:when test="${empty employeeDetail.teamName()}">
                        <span class="muted-note"><spring:message code="availability.no-team"/></span>
                    </c:when>
                    <c:otherwise><c:out value="${employeeDetail.teamName()}"/></c:otherwise>
                </c:choose>
            </dd>

            <dt><spring:message code="availability.status.header"/></dt>
            <dd><spring:message code="availability.status.${employeeDetail.status()}.description"/></dd>
        </dl>
    </section>
</t:layout>
