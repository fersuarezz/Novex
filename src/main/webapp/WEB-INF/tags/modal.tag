<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>

<%@ attribute name="id" required="true" %>
<%@ attribute name="titleKey" required="true" %>
<%@ attribute name="actions" fragment="true" %>
<%@ attribute name="styleClass" %>

<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>

<spring:message code="common.close" var="txtClose" htmlEscape="true"/>

<dialog id="${id}" class="modal ${styleClass}" aria-labelledby="${id}-title">
    <div class="modal__header">
        <h2 id="${id}-title" class="modal__title"><spring:message code="${titleKey}"/></h2>
        <button type="button" class="btn-icon" data-modal-close aria-label="${txtClose}" title="${txtClose}">
            <i class="fa-solid fa-xmark" aria-hidden="true"></i>
        </button>
    </div>
    <div class="modal__body">
        <jsp:doBody/>
    </div>
    <c:if test="${not empty actions}">
        <form method="dialog" class="modal__actions">
            <jsp:invoke fragment="actions"/>
        </form>
    </c:if>
</dialog>
