<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="claim" required="true" type="java.lang.Integer" %>
<%@ attribute name="reissueOf" type="java.lang.Long" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%-- Si el recibo es una reemisión: lo destaca como reclamación y dice qué recibo reemite --%>
<c:if test="${claim > 0}">
    <span class="claim-tag">
        <i class="fa-solid fa-rotate-right" aria-hidden="true"></i>
        <spring:message code="receipt.claim.label"/>
    </span>
    <span class="cell-secondary">
        <spring:message code="receipt.claim.reissueOf" arguments="${reissueOf}"/>
    </span>
</c:if>
