<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>

<%@ attribute name="titleKey" required="true" %>
<%@ attribute name="wide" required="false" type="java.lang.Boolean" %>

<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>

<!DOCTYPE html>
<html lang="${pageContext.response.locale.language}">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="color-scheme" content="light">
    <meta name="theme-color" content="#f2f2f7">
    <title><spring:message code="${titleKey}"/></title>
    <link rel="stylesheet" href="<c:url value='/resources/css/variables.css'/>">
    <link rel="stylesheet" href="<c:url value='/resources/css/estilos.css'/>">
    <link rel="stylesheet" href="https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.5.2/css/all.min.css" referrerpolicy="no-referrer">
    <link rel="stylesheet" href="<c:url value='/resources/css/components.css'/>">
    <link rel="stylesheet" href="<c:url value='/resources/css/sidebar.css'/>">
    <link rel="stylesheet" href="<c:url value='/resources/css/glass.css'/>">
    <script>
        /* Aplica el estado guardado antes de pintar para evitar parpadeos */
        try {
            if (localStorage.getItem('sidebar.collapsed') === '1') {
                document.documentElement.classList.add('sidebar-collapsed');
            }
        } catch (e) { /* almacenamiento no disponible */ }
    </script>
</head>
<body>
    <aside class="sidebar" id="sidebar">
        <div class="sidebar__top">
            <button type="button" class="btn-icon" id="sidebar-toggle"
                    aria-controls="sidebar" aria-expanded="true"
                    data-label-collapse="<spring:message code='nav.sidebar.collapse' htmlEscape='true'/>"
                    data-label-expand="<spring:message code='nav.sidebar.expand' htmlEscape='true'/>">
                <i class="fa-solid fa-bars" aria-hidden="true"></i>
            </button>
        </div>

        <nav class="sidebar__nav" aria-label="<spring:message code='nav.sidebar.label'/>">
            <ul class="sidebar__list">
                <t:sidebar-link href="/home" icon="fa-house" labelKey="nav.home"/>
            </ul>

            <%-- Menú original; se irá repartiendo en grupos propios a medida que avance el sprint --%>
            <div class="sidebar__group">
                <button type="button" class="sidebar__group-toggle" aria-expanded="true" aria-controls="sidebar-group-legacy">
                    <i class="fa-solid fa-folder-open sidebar__icon" aria-hidden="true"></i>
                    <span class="sidebar__label"><spring:message code="nav.sidebar.legacy"/></span>
                    <i class="fa-solid fa-chevron-down sidebar__chevron" aria-hidden="true"></i>
                </button>
                <ul class="sidebar__list" id="sidebar-group-legacy">
                    <c:if test="${currentProfile.role() == 'ADMIN'}">
                        <t:sidebar-link href="/employees" icon="fa-users" labelKey="nav.employees"/>
                        <t:sidebar-link href="/teams" icon="fa-people-group" labelKey="nav.teams"/>
                        <t:sidebar-link href="/availability/facilities" icon="fa-calendar-check" labelKey="nav.availability"/>
                    </c:if>
                    <c:if test="${currentProfile.role() == 'ADMIN' or currentProfile.role() == 'EMPLOYEE'}">
                        <t:sidebar-link href="/facilities" icon="fa-building" labelKey="nav.facilities"/>
                        <t:sidebar-link href="/tickets" icon="fa-ticket" labelKey="nav.tickets"/>
                    </c:if>
                    <c:if test="${currentProfile.role() == 'ADMIN'}">
                        <t:sidebar-link href="/absencerequest/pending" icon="fa-inbox" labelKey="nav.absenceAdmin"/>
                    </c:if>
                    <c:if test="${currentProfile.role() == 'EMPLOYEE'}">
                        <t:sidebar-link href="/absencerequest" icon="fa-umbrella-beach" labelKey="nav.absenceRequest"/>
                    </c:if>
                </ul>
            </div>

            <div class="sidebar__group">
                <button type="button" class="sidebar__group-toggle" aria-expanded="true" aria-controls="sidebar-group-devtools">
                    <i class="fa-solid fa-screwdriver-wrench sidebar__icon" aria-hidden="true"></i>
                    <span class="sidebar__label"><spring:message code="nav.sidebar.devtools"/></span>
                    <i class="fa-solid fa-chevron-down sidebar__chevron" aria-hidden="true"></i>
                </button>
                <ul class="sidebar__list" id="sidebar-group-devtools">
                    <t:sidebar-link href="/dev-tools" icon="fa-terminal" labelKey="nav.devtools"/>
                </ul>
            </div>
        </nav>

        <form method="post" action="<c:url value='/profile/change'/>" class="profile-selector sidebar__profile">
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
    </aside>

    <div class="app-body">
        <main class="container${wide ? ' container--wide' : ''}">
            <jsp:doBody/>
        </main>
        <footer class="site-footer">
            <div class="container">IPS2026-PL41</div>
        </footer>
    </div>
    <script src="<c:url value='/resources/scripts/sidebar.js'/>"></script>
    <script src="<c:url value='/resources/scripts/toast.js'/>"></script>
</body>
</html>