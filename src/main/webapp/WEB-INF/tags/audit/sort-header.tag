<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="property" required="true" description="Propiedad de AuditSortField, p. ej. occurredAt" %>
<%@ attribute name="labelKey" required="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%-- Cabecera de una columna que se puede ordenar. Lee del modelo el orden actual (sortProperty, sortDirection), los
     filtros (filterParams) y el tamaño de página, para no perderlos. Al pulsarla se vuelve a la primera página; la
     segunda vez invierte el orden. La fecha empieza por la más reciente y el resto, de la A a la Z. --%>
<c:set var="active" value="${requestScope.sortProperty == property}"/>
<c:set var="ascending" value="${requestScope.sortDirection == 'asc'}"/>
<c:set var="nextDirection" value="${active ? (ascending ? 'desc' : 'asc') : (property == 'occurredAt' ? 'desc' : 'asc')}"/>
<c:url var="href" value="/audit/log">
    <c:forEach var="p" items="${requestScope.filterParams}"><c:param name="${p.key}" value="${p.value}"/></c:forEach>
    <c:param name="size" value="${requestScope.page.size}"/>
    <c:param name="sort" value="${property},${nextDirection}"/>
</c:url>
<th scope="col" aria-sort="${active ? (ascending ? 'ascending' : 'descending') : 'none'}">
    <a class="sort-link${active ? ' is-active' : ''}" href="${href}">
        <spring:message code="${labelKey}"/>
        <i class="fa-solid ${active ? (ascending ? 'fa-sort-up' : 'fa-sort-down') : 'fa-sort'}" aria-hidden="true"></i>
    </a>
</th>
