<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="labelKey" required="true" %>
<%@ attribute name="hintKey" required="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%-- Una cifra destacada de un resumen. El valor va en el cuerpo del tag --%>
<div class="audit-stat">
    <dt class="audit-stat__label"><spring:message code="${labelKey}"/></dt>
    <dd class="audit-stat__value"><jsp:doBody/></dd>
    <c:if test="${not empty hintKey}">
        <dd class="audit-stat__hint"><spring:message code="${hintKey}"/></dd>
    </c:if>
</div>
