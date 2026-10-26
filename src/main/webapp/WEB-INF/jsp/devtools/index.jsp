<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<t:layout titleKey="devtools.title">
    <div class="page-header">
        <h1><spring:message code="devtools.title"/></h1>
    </div>

    <div class="actions" data-error-msg="<spring:message code='error.unexpected' htmlEscape='true'/>">
        <form class="api-form" method="post" action="<c:url value='/api/dev-tools/reset'/>">
            <button type="submit" class="btn">
                <spring:message code="devtools.reset"/>
            </button>
        </form>

        <form class="api-form" method="post" action="<c:url value='/api/dev-tools/load'/>">
            <button type="submit" class="btn btn-primary">
                <spring:message code="devtools.load"/>
            </button>
        </form>
    </div>

    <div class="actions actions--right">
        <a class="btn btn-primary" href="<c:url value='/home'/>">
            <spring:message code="devtools.goToApp"/> <i class="fa-solid fa-arrow-right" aria-hidden="true"></i>
        </a>
    </div>

    <script src="<c:url value='/resources/scripts/devTools/devtools.js'/>"></script>
</t:layout>
