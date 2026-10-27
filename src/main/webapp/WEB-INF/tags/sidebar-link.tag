<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>

<%@ attribute name="href" required="true" %>
<%@ attribute name="icon" required="true" %>
<%@ attribute name="labelKey" required="true" %>

<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>

<c:url var="url" value="${href}"/>
<c:set var="prefix" value="${url}/"/>
<c:set var="uri" value="${empty requestScope['jakarta.servlet.forward.request_uri'] ? pageContext.request.requestURI : requestScope['jakarta.servlet.forward.request_uri']}"/>
<spring:message code="${labelKey}" var="label"/>
<li>
    <a class="sidebar__link${uri == url or fn:startsWith(uri, prefix) ? ' is-active' : ''}" href="${url}" title="${label}"
       ${uri == url or fn:startsWith(uri, prefix) ? 'aria-current="page"' : ''}>
        <i class="fa-solid ${icon} sidebar__icon" aria-hidden="true"></i>
        <span class="sidebar__label">${label}</span>
    </a>
</li>
