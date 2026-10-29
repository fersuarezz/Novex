<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>

<%@ attribute name="id" required="true" description="Sufijo del identificador del grupo" %>
<%@ attribute name="icon" required="true" %>
<%@ attribute name="labelKey" required="true" %>

<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>

<%-- Grupo plegable del menú lateral; su contenido son los sidebar-link --%>
<div class="sidebar__group">
    <button type="button" class="sidebar__group-toggle" aria-expanded="true" aria-controls="sidebar-group-${id}">
        <i class="fa-solid ${icon} sidebar__icon" aria-hidden="true"></i>
        <span class="sidebar__label"><spring:message code="${labelKey}"/></span>
        <i class="fa-solid fa-chevron-down sidebar__chevron" aria-hidden="true"></i>
    </button>
    <ul class="sidebar__list" id="sidebar-group-${id}">
        <jsp:doBody/>
    </ul>
</div>
