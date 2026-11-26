<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<t:layout titleKey="ticket.list.titulo">
    <div class="page-header">
        <h1><spring:message code="ticket.list.titulo"/></h1>
        <a class="btn btn-primary" href="<c:url value='/tickets/new'/>"><spring:message code="ticket.new"/></a>
    </div>

    <c:set var="activeFilters" value="${(empty filter.from() ? 0 : 1) + (empty filter.to() ? 0 : 1)
            + (empty filter.type() ? 0 : 1) + (empty filter.assigneeId() ? 0 : 1) + (empty filter.reporterId() ? 0 : 1)}"/>

    <div class="toolbar">
        <details class="filter-menu" data-filter-menu>
            <summary class="btn">
                <i class="fa-solid fa-sliders" aria-hidden="true"></i>
                <spring:message code="ticket.filter.apply"/>
                <c:if test="${activeFilters > 0}"><span class="filter-menu__count">${activeFilters}</span></c:if>
            </summary>

            <form method="get" action="<c:url value='/tickets'/>" class="filter-menu__panel form-grid"
                  aria-label="<spring:message code='ticket.filter'/>">
                <input type="hidden" name="size" value="${ticketPage.size}"/>
                <label class="form-field">
                    <spring:message code="ticket.filter.from"/>
                    <input type="date" name="from" value="${filter.from()}"/>
                </label>
                <label class="form-field">
                    <spring:message code="ticket.filter.to"/>
                    <input type="date" name="to" value="${filter.to()}"/>
                </label>
                <label class="form-field form-field--full">
                    <spring:message code="ticket.type"/>
                    <select name="type">
                        <option value=""><spring:message code="ticket.filter.all"/></option>
                        <c:forEach var="tipo" items="${ticketTypes}">
                            <option value="${tipo}" ${filter.type() == tipo ? 'selected' : ''}>
                                <spring:message code="ticket.type.${tipo}"/>
                            </option>
                        </c:forEach>
                    </select>
                </label>
                <label class="form-field form-field--full">
                    <spring:message code="ticket.filter.assignee"/>
                    <select name="assigneeId">
                        <option value=""><spring:message code="ticket.filter.all"/></option>
                        <c:forEach var="e" items="${employees}">
                            <option value="${e.id()}" ${filter.assigneeId() == e.id() ? 'selected' : ''}>
                                <c:out value="${e.name()} ${e.surname()}"/>
                            </option>
                        </c:forEach>
                    </select>
                </label>
                <label class="form-field form-field--full">
                    <spring:message code="ticket.filter.reporter"/>
                    <select name="reporterId">
                        <option value=""><spring:message code="ticket.filter.all"/></option>
                        <c:forEach var="e" items="${employees}">
                            <option value="${e.id()}" ${filter.reporterId() == e.id() ? 'selected' : ''}>
                                <c:out value="${e.name()} ${e.surname()}"/>
                            </option>
                        </c:forEach>
                    </select>
                </label>
                <div class="actions actions--between form-field--full">
                    <a class="btn" href="<c:url value='/tickets'><c:param name='size' value='${ticketPage.size}'/></c:url>">
                        <spring:message code="ticket.filter.clear"/></a>
                    <button type="submit" class="btn btn-primary"><spring:message code="ticket.filter.show"/></button>
                </div>
            </form>
        </details>
    </div>

    <div class="table-card">
        <c:choose>
            <c:when test="${empty tickets}">
                <p class="empty-state"><spring:message code="ticket.list.empty"/></p>
            </c:when>
            <c:otherwise>
                <table class="data-table">
                    <thead>
                        <tr>
                            <th><spring:message code="ticket.id"/></th>
                            <th><spring:message code="ticket.type"/></th>
                            <th><spring:message code="ticket.status"/></th>
                            <th><spring:message code="ticket.facility"/></th>
                            <th><spring:message code="ticket.openedOn"/></th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:forEach var="ticket" items="${tickets}">
                            <%-- "En reparación" no se guarda: es tener una orden en curso --%>
                            <c:set var="inRepair" value="${ticketsInRepair.contains(ticket.id())}"/>
                            <c:set var="statusKey" value="${inRepair ? 'IN_REPAIR' : ticket.status()}"/>
                            <c:choose>
                                <c:when test="${inRepair}"><c:set var="statusChip" value="chip--warning"/></c:when>
                                <c:when test="${ticket.status() == 'ASSIGNED'}"><c:set var="statusChip" value="chip--primary"/></c:when>
                                <c:when test="${ticket.status() == 'PENDING_RESPONSE'}"><c:set var="statusChip" value="chip--warning"/></c:when>
                                <c:otherwise><c:set var="statusChip" value=""/></c:otherwise>
                            </c:choose>
                            <tr class="${ticket.status() == 'CLOSED' ? 'is-past' : ''}">
                                <td class="nowrap">
                                    <a class="cell-primary row-link" href="<c:url value='/tickets/${ticket.id()}'/>">#${ticket.id()}</a>
                                </td>
                                <td><spring:message code="ticket.type.${ticket.type()}"/></td>
                                <td>
                                    <span class="chip ${statusChip}">
                                        <spring:message code="ticket.status.${statusKey}"/>
                                    </span>
                                </td>
                                <td><c:out value="${facilityNames[ticket.facilityId()]}" default="#${ticket.facilityId()}"/></td>
                                <td class="nowrap"><t:date-label value="${ticket.openedOn()}"/></td>
                            </tr>
                        </c:forEach>
                    </tbody>
                </table>
            </c:otherwise>
        </c:choose>
    </div>

    <c:if test="${ticketPage.totalElements > 0}">
        <%-- Dentro de Spring la página empieza en 0; en la URL empieza en 1 (WebConfig) --%>
        <c:url var="prevUrl" value="/tickets">
            <c:param name="page" value="${ticketPage.number}"/>
            <c:param name="size" value="${ticketPage.size}"/>
            <c:param name="from" value="${filter.from()}"/>
            <c:param name="to" value="${filter.to()}"/>
            <c:param name="type" value="${filter.type()}"/>
            <c:param name="assigneeId" value="${filter.assigneeId()}"/>
            <c:param name="reporterId" value="${filter.reporterId()}"/>
        </c:url>
        <c:url var="nextUrl" value="/tickets">
            <c:param name="page" value="${ticketPage.number + 2}"/>
            <c:param name="size" value="${ticketPage.size}"/>
            <c:param name="from" value="${filter.from()}"/>
            <c:param name="to" value="${filter.to()}"/>
            <c:param name="type" value="${filter.type()}"/>
            <c:param name="assigneeId" value="${filter.assigneeId()}"/>
            <c:param name="reporterId" value="${filter.reporterId()}"/>
        </c:url>

        <nav class="pagination" aria-label="<spring:message code='ticket.list.pagination'/>">
            <form method="get" action="<c:url value='/tickets'/>" class="pagination__size">
                <label for="size"><spring:message code="ticket.list.pageSize"/></label>
                <%-- No se envía page: al cambiar el tamaño se vuelve a la primera página --%>
                <input type="hidden" name="from" value="${filter.from()}"/>
                <input type="hidden" name="to" value="${filter.to()}"/>
                <input type="hidden" name="type" value="${filter.type()}"/>
                <input type="hidden" name="assigneeId" value="${filter.assigneeId()}"/>
                <input type="hidden" name="reporterId" value="${filter.reporterId()}"/>
                <select id="size" name="size" onchange="this.form.submit()">
                    <c:forEach var="s" items="${pageSizes}">
                        <option value="${s}" ${s == ticketPage.size ? 'selected' : ''}>${s}</option>
                    </c:forEach>
                </select>
            </form>

            <div class="pagination__nav">
                <c:choose>
                    <c:when test="${ticketPage.hasPrevious()}">
                        <a class="btn btn-sm" href="${prevUrl}" rel="prev">&laquo; <spring:message code="ticket.list.previous"/></a>
                    </c:when>
                    <c:otherwise>
                        <span class="btn btn-sm" aria-disabled="true">&laquo; <spring:message code="ticket.list.previous"/></span>
                    </c:otherwise>
                </c:choose>

                <span class="pagination__status">
                    <spring:message code="ticket.list.pageOf" arguments="${ticketPage.number + 1},${ticketPage.totalPages}"/>
                </span>

                <c:choose>
                    <c:when test="${ticketPage.hasNext()}">
                        <a class="btn btn-sm" href="${nextUrl}" rel="next"><spring:message code="ticket.list.next"/> &raquo;</a>
                    </c:when>
                    <c:otherwise>
                        <span class="btn btn-sm" aria-disabled="true"><spring:message code="ticket.list.next"/> &raquo;</span>
                    </c:otherwise>
                </c:choose>
            </div>
        </nav>
    </c:if>
    <script src="<c:url value='/resources/scripts/tickets/filter-menu.js'/>"></script>
</t:layout>
