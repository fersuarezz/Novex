<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>

<%@ attribute name="titleKey" required="true" %>
<%@ attribute name="wide" required="false" type="java.lang.Boolean" %>

<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>

<!DOCTYPE html>
<html lang="${pageContext.response.locale.language}">
<head>
    <meta charset="UTF-8">
    <title><spring:message code="${titleKey}"/></title>
    <link rel="stylesheet" href="<c:url value='/resources/css/variables.css'/>">
    <link rel="stylesheet" href="<c:url value='/resources/css/estilos.css'/>">
    <link rel="stylesheet" href="https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.5.2/css/all.min.css" referrerpolicy="no-referrer">
    <link rel="stylesheet" href="<c:url value='/resources/css/components.css'/>">
</head>
<body>
    <header class="site-header">
        <nav class="container nav-bar">
            <a href="<c:url value='/'/>"><spring:message code="nav.home"/></a>
            <c:if test="${currentProfile.role().name() == 'ADMIN'}">
                <a href="<c:url value='/employees'/>"><spring:message code="nav.employees"/></a>
            </c:if>
            <c:if test="${currentProfile.role() == 'ADMIN'}">
                <a href="<c:url value='/teams'/>"><spring:message code="nav.teams"/></a>
            </c:if>
            <c:if test="${currentProfile.role() == 'ADMIN'}">
            <a href="<c:url value='/availability/facilities'/>"><spring:message code="nav.availability"/></a>
            </c:if>
            <c:if test="${currentProfile.role() == 'ADMIN' or currentProfile.role() == 'EMPLOYEE'}">
                <a href="<c:url value='/facilities'/>"><spring:message code="nav.facilities"/></a>
            </c:if>
            <c:if test="${currentProfile.role() == 'ADMIN' or currentProfile.role() == 'EMPLOYEE'}">
                <a href="<c:url value='/tickets'/>"><spring:message code="nav.tickets"/></a>
            </c:if>
            <c:if test="${currentProfile.role() == 'ADMIN'}">
                <a href="<c:url value='/absencerequest/pending'/>"><spring:message code="nav.absenceAdmin"/></a>
            </c:if>
            <c:if test="${currentProfile.role() == 'EMPLOYEE'}">
                <a href="<c:url value='/absencerequest'/>"><spring:message code="nav.absenceRequest"/></a>
            </c:if>
            <form method="post" action="<c:url value='/profile/change'/>" class="profile-selector">
                <select id="profile-select" name="userId" aria-label="<spring:message code='profile.selector.label'/>" onchange="this.form.submit()">
                    <c:forEach var="p" items="${activeProfiles}">
                        <option value="${p.id()}" ${p.id() == currentProfile.id() ? 'selected' : ''}>
                            <c:out value="${p.name()} ${p.surname()}"/>
                            (<spring:message code="role.${p.role()}"/>)
                        </option>
                    </c:forEach>
                </select>
                <noscript>
                    <button type="submit"><spring:message code="profile.selector.submit"/></button>
                </noscript>
            </form>
        </nav>
    </header>
    <main class="container${wide ? ' container--wide' : ''}">
        <jsp:doBody/>
    </main>
    <footer class="site-footer">
        <div class="container">IPS2026-PL41</div>
    </footer>
    <script src="<c:url value='/resources/scripts/toast.js'/>"></script>
    <script src="<c:url value='/resources/scripts/expandable-rows.js'/>"></script>
</body>
</html>