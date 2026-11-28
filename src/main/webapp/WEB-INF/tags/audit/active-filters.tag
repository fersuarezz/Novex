<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true"
        import="java.time.format.DateTimeFormatter" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%-- Los filtros puestos, como cápsulas que se quitan de una en una sin abrir el menú. Lee del modelo los filtros
     (query, filterParams), el tamaño de página y el orden, para no perderlos. El usuario va por su seudónimo --%>
<c:set var="params" value="${requestScope.filterParams}"/>
<c:set var="query" value="${requestScope.query}"/>
<c:if test="${not empty params}">
    <c:set var="dateFormat" value="${DateTimeFormatter.ofPattern('dd/MM/yyyy')}"/>
    <ul class="audit-active-filters" aria-label="<spring:message code='audit.filter.active'/>">
        <c:forEach var="p" items="${params}">
            <c:url var="removeUrl" value="/audit/log">
                <c:forEach var="other" items="${params}">
                    <c:if test="${other.key != p.key}"><c:param name="${other.key}" value="${other.value}"/></c:if>
                </c:forEach>
                <c:param name="size" value="${requestScope.page.size}"/>
                <c:param name="sort" value="${requestScope.sortProperty},${requestScope.sortDirection}"/>
            </c:url>
            <spring:message code="audit.filter.${p.key}" var="name"/>
            <li class="audit-filter-chip">
                <span class="audit-filter-chip__name">${name}</span>
                <span class="audit-filter-chip__value">
                    <c:choose>
                        <c:when test="${p.key == 'from'}">${dateFormat.format(query.from())}</c:when>
                        <c:when test="${p.key == 'to'}">${dateFormat.format(query.to())}</c:when>
                        <c:when test="${p.key == 'actor'}"><c:out value="${p.value}"/></c:when>
                        <c:when test="${p.key == 'role'}"><spring:message code="audit.actorRole.${p.value}"/></c:when>
                        <c:when test="${p.key == 'module'}"><spring:message code="audit.module.${p.value}"/></c:when>
                        <c:otherwise><spring:message code="audit.action.${p.value}"/></c:otherwise>
                    </c:choose>
                </span>
                <a class="audit-filter-chip__remove" href="${removeUrl}"
                   aria-label="<spring:message code='audit.filter.removeOne' arguments='${name}'/>">
                    <i class="fa-solid fa-xmark" aria-hidden="true"></i>
                </a>
            </li>
        </c:forEach>
        <c:if test="${params.size() > 1}">
            <li>
                <a class="audit-active-filters__clear" href="<c:url value='/audit/log'><c:param name='size' value='${requestScope.page.size}'/></c:url>">
                    <spring:message code="audit.filter.clear"/></a>
            </li>
        </c:if>
    </ul>
</c:if>
