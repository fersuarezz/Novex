<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="active" required="true" description="log o summary" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%-- Las dos vistas del auditor --%>
<nav class="tabs audit-tabs" aria-label="<spring:message code='audit.tabs.label'/>">
    <a class="tab ${active == 'log' ? 'tab-active' : ''}" href="<c:url value='/audit/log'/>"
       ${active == 'log' ? 'aria-current="page"' : ''}><spring:message code="audit.tabs.log"/></a>
    <a class="tab ${active == 'summary' ? 'tab-active' : ''}" href="<c:url value='/audit/summary'/>"
       ${active == 'summary' ? 'aria-current="page"' : ''}><spring:message code="audit.tabs.summary"/></a>
</nav>
