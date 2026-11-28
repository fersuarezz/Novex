<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>

<%@ attribute name="hasOrder" type="java.lang.Boolean" required="true" %>
<%@ attribute name="canManage" type="java.lang.Boolean" required="true" %>
<%@ attribute name="canClose" type="java.lang.Boolean" required="true" %>

<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>

<c:choose>
    <c:when test="${not hasOrder}">
        <c:if test="${canManage}">
            <button type="button" class="btn" data-modal-open="repair-modal">
                <spring:message code="repair.open"/>
            </button>
        </c:if>
    </c:when>
    <c:otherwise>
        <c:if test="${canManage}">
            <button type="button" class="btn" data-modal-open="repair-extend-modal">
                <spring:message code="repair.extend"/>
            </button>
        </c:if>
        <c:if test="${canClose}">
            <button type="submit" class="btn" form="repair-close-form">
                <spring:message code="repair.close"/>
            </button>
        </c:if>
    </c:otherwise>
</c:choose>
