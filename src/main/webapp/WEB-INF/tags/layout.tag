<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>

<%@ attribute name="titleKey" required="true" %>
<%@ attribute name="wide" required="false" type="java.lang.Boolean" %>
<%-- Sin menú lateral: para las páginas de quien aún no ha iniciado sesión --%>
<%@ attribute name="bare" required="false" type="java.lang.Boolean" %>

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
        /* Aplica el estado guardado antes de pintar para evitar parpadeos.
           En pantallas pequeñas el menú arranca siempre plegado: desplegado se
           superpone al contenido (mismo umbral que sidebar.css: 48rem) */
        try {
            var estrecha = window.matchMedia('(max-width: 48rem)').matches;
            if (estrecha || localStorage.getItem('sidebar.collapsed') === '1') {
                document.documentElement.classList.add('sidebar-collapsed');
            }
        } catch (e) { /* almacenamiento no disponible */ }
    </script>
</head>
<body>
    <c:if test="${not bare}">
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
            <c:set var="isAdmin" value="${currentRoles.contains('ADMIN')}"/>
            <c:set var="isEmployee" value="${currentRoles.contains('EMPLOYEE')}"/>
            <c:set var="isClient" value="${currentRoles.contains('CLIENT')}"/>
            <c:set var="isAuditor" value="${currentRoles.contains('AUDITOR')}"/>

            <ul class="sidebar__list">
                <%-- El mapa es para el personal y los socios; el auditor externo solo tiene su vista --%>
                <c:if test="${isAdmin or isEmployee or isClient}">
                    <t:sidebar-link href="/map" icon="fa-map-location-dot" labelKey="nav.home"/>
                </c:if>
                <c:if test="${isAdmin}">
                    <t:sidebar-link href="/dashboard" icon="fa-chart-pie" labelKey="nav.dashboard"/>
                    <t:sidebar-link href="/rentals" icon="fa-building-user" labelKey="nav.rentals"/>
                </c:if>
                <c:if test="${isClient}">
                    <t:sidebar-link href="/my-profile" icon="fa-user" labelKey="nav.myProfile"/>
                </c:if>
            </ul>

            <c:if test="${isAuditor}">
                <t:sidebar-group id="audit" icon="fa-magnifying-glass-chart" labelKey="nav.sidebar.audit">
                    <t:sidebar-link href="/audit/log" icon="fa-list-check" labelKey="nav.auditLog"/>
                    <t:sidebar-link href="/audit/summary" icon="fa-table" labelKey="nav.auditSummary"/>
                </t:sidebar-group>
            </c:if>

            <c:if test="${isAdmin or isClient}">
                <t:sidebar-group id="activities" icon="fa-graduation-cap" labelKey="nav.sidebar.activities">
                    <c:if test="${isAdmin}">
                        <t:sidebar-link href="/courses" icon="fa-chalkboard-user" labelKey="nav.courses"/>
                    </c:if>
                    <c:if test="${isClient}">
                        <t:sidebar-link href="/my-courses" icon="fa-graduation-cap" labelKey="nav.myCourses"/>
                        <t:sidebar-link href="/my-bookings" icon="fa-calendar-plus" labelKey="nav.myBookings"/>
                        <t:sidebar-link href="/passes" icon="fa-ticket-simple" labelKey="nav.passes"/>
                        <%-- Si además es personal, ya tiene instalaciones en mantenimiento --%>
                        <c:if test="${not (isAdmin or isEmployee)}">
                            <t:sidebar-link href="/facilities" icon="fa-building" labelKey="nav.facilities"/>
                        </c:if>
                    </c:if>
                </t:sidebar-group>
            </c:if>

            <c:if test="${isAdmin}">
                <t:sidebar-group id="billing" icon="fa-file-invoice-dollar" labelKey="nav.sidebar.billing">
                    <t:sidebar-link href="/receipts" icon="fa-receipt" labelKey="nav.receipts"/>
                </t:sidebar-group>
            </c:if>

            <c:if test="${isAdmin or isEmployee}">
                <t:sidebar-group id="staff" icon="fa-users" labelKey="nav.sidebar.staff">
                    <c:if test="${isAdmin}">
                        <t:sidebar-link href="/employees" icon="fa-user-tie" labelKey="nav.employees"/>
                        <t:sidebar-link href="/availability/facilities" icon="fa-calendar-check" labelKey="nav.availability"/>
                        <t:sidebar-link href="/absencerequest/pending" icon="fa-inbox" labelKey="nav.absenceAdmin"/>
                        <t:sidebar-link href="/auditors" icon="fa-user-shield" labelKey="nav.auditors"/>
                    </c:if>
                    <c:if test="${isEmployee}">
                        <t:sidebar-link href="/absencerequest" icon="fa-umbrella-beach" labelKey="nav.absenceRequest"/>
                    </c:if>
                </t:sidebar-group>

                <t:sidebar-group id="maintenance" icon="fa-wrench" labelKey="nav.sidebar.maintenance">
                    <t:sidebar-link href="/facilities" icon="fa-building" labelKey="nav.facilities"/>
                    <c:if test="${isAdmin}">
                        <t:sidebar-link href="/teams" icon="fa-people-group" labelKey="nav.teams"/>
                    </c:if>
                    <t:sidebar-link href="/tickets" icon="fa-ticket" labelKey="nav.tickets"/>
                </t:sidebar-group>
            </c:if>

            <c:if test="${devToolsEnabled}">
                <t:sidebar-group id="devtools" icon="fa-screwdriver-wrench" labelKey="nav.sidebar.devtools">
                    <t:sidebar-link href="/dev-tools/database" icon="fa-database" labelKey="nav.devtools.database"/>
                    <t:sidebar-link href="/dev-tools/facilities" icon="fa-building" labelKey="nav.devtools.facilities"/>
                </t:sidebar-group>
            </c:if>
        </nav>

        <c:choose>
            <c:when test="${loginRequired}">
                <%-- Con el inicio de sesión exigido no se cambia de usuario: se muestra quién ha entrado y se sale --%>
                <form method="post" action="<c:url value='/logout'/>" class="sidebar__profile sidebar__session">
                    <span class="sidebar__user"><i class="fa-solid fa-circle-user" aria-hidden="true"></i>
                        <c:out value="${currentProfile.name()} ${currentProfile.surname()}"/></span>
                    <button type="submit" class="btn btn-sm"><i class="fa-solid fa-right-from-bracket" aria-hidden="true"></i>
                        <spring:message code="account.logout"/></button>
                </form>
            </c:when>
            <c:otherwise>
            <form method="post" action="<c:url value='/profile/change'/>" class="profile-selector sidebar__profile">
                <select id="profile-select" name="userId" aria-label="<spring:message code='profile.selector.label'/>" onchange="this.form.submit()">
                    <c:forEach var="p" items="${activeProfiles}">
                        <option value="${p.id()}" ${p.id() == currentProfile.id() ? 'selected' : ''}>
                            <c:out value="${p.name()} ${p.surname()}"/>
                            <c:if test="${not empty profileRoles[p.id()]}">
                                (<c:forEach var="r" items="${profileRoles[p.id()]}" varStatus="s"><spring:message code="role.${r}"/>${s.last ? '' : ', '}</c:forEach>)
                            </c:if>
                        </option>
                    </c:forEach>
                </select>
                <noscript>
                    <button type="submit"><spring:message code="profile.selector.submit"/></button>
                </noscript>
            </form>
            </c:otherwise>
        </c:choose>
    </aside>
    </c:if>

    <div class="app-body">
        <main class="container${wide ? ' container--wide' : ''}">
            <jsp:doBody/>
        </main>
        <footer class="site-footer">
            <div class="container">IPS2026-PL41</div>
        </footer>
    </div>
    <c:if test="${not bare}">
    <script src="<c:url value='/resources/scripts/sidebar.js'/>"></script>
    </c:if>
    <script src="<c:url value='/resources/scripts/toast.js'/>"></script>
</body>
</html>