<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%-- Ventana para exportar: formato, periodo y qué datos. Se abre con un botón data-modal-open="export-modal".
     Lee del modelo exportView (log o summary), exportRange, exportSections y formats; en el registro, además, sus filtros
     (filterParams) y su orden, que viajan ocultos. Cada dato dice en data-formats qué formatos lo admiten: el script
     desactiva los que no van en el formato elegido. Sin script, el servidor ignora lo que no admite el formato --%>
<c:set var="view" value="${requestScope.exportView}"/>
<c:set var="range" value="${requestScope.exportRange}"/>
<c:set var="params" value="${requestScope.filterParams}"/>
<spring:message code="common.close" var="txtClose" htmlEscape="true"/>

<dialog id="export-modal" class="modal audit-export" aria-labelledby="export-modal-title">
    <form method="post" action="<c:url value='/audit/export'/>" class="audit-export__form" data-export-form>
        <div class="modal__header">
            <h2 id="export-modal-title" class="modal__title"><spring:message code="audit.export.dialog.title"/></h2>
            <button type="button" class="btn-icon" data-modal-close aria-label="${txtClose}" title="${txtClose}">
                <i class="fa-solid fa-xmark" aria-hidden="true"></i>
            </button>
        </div>

        <div class="modal__body">
            <p class="audit-export__intro"><spring:message code="audit.export.dialog.intro"/></p>

            <fieldset class="audit-export__group">
                <legend><spring:message code="audit.export.dialog.format"/></legend>
                <div class="audit-export__formats">
                    <c:forEach var="f" items="${requestScope.formats}" varStatus="st">
                        <label class="audit-export__format">
                            <input type="radio" name="format" value="${f}" ${st.first ? 'checked' : ''} data-export-format/>
                            <i class="fa-solid ${f == 'XLSX' ? 'fa-file-excel' : f == 'PDF' ? 'fa-file-pdf' : 'fa-file-csv'}" aria-hidden="true"></i>
                            <span class="audit-export__format-name"><spring:message code="audit.export.format.${f}"/></span>
                            <span class="audit-export__format-hint"><spring:message code="audit.export.format.${f}.hint"/></span>
                        </label>
                    </c:forEach>
                </div>
            </fieldset>

            <fieldset class="audit-export__group">
                <legend><spring:message code="audit.export.dialog.period"/></legend>
                <div class="audit-export__period">
                    <label class="form-field">
                        <spring:message code="audit.filter.from"/>
                        <input type="date" name="from" value="${range.from()}" required/>
                    </label>
                    <label class="form-field">
                        <spring:message code="audit.filter.to"/>
                        <input type="date" name="to" value="${range.to()}" required/>
                    </label>
                </div>
            </fieldset>

            <fieldset class="audit-export__group">
                <legend><spring:message code="audit.export.dialog.data"/></legend>
                <ul class="audit-export__sections">
                    <c:forEach var="s" items="${requestScope.exportSections}">
                        <c:set var="supported" value=""/>
                        <c:forEach var="f" items="${requestScope.formats}">
                            <c:if test="${f.supports(s)}"><c:set var="supported" value="${supported} ${f}"/></c:if>
                        </c:forEach>
                        <c:set var="checked" value="${view == 'log' ? s == 'LOG' : s != 'LOG'}"/>
                        <li>
                            <label class="audit-export__section" data-formats="${supported}">
                                <input type="checkbox" name="sections" value="${s}" ${checked ? 'checked' : ''} data-export-section/>
                                <span class="kpi-icon ${s == 'ECONOMIC' ? 'kpi-icon--REVENUE' : s == 'INCIDENTS' ? 'kpi-icon--INCIDENT_STATUS'
                                        : s == 'USAGE' ? 'kpi-icon--FACILITY_USAGE' : s == 'REPAIRS' ? 'kpi-icon--INCIDENT_RESOLUTION_TIME'
                                        : 'kpi-icon--PASS_SALES'}" aria-hidden="true">
                                    <i class="fa-solid ${s == 'ECONOMIC' ? 'fa-euro-sign' : s == 'INCIDENTS' ? 'fa-triangle-exclamation'
                                            : s == 'USAGE' ? 'fa-building' : s == 'REPAIRS' ? 'fa-screwdriver-wrench' : 'fa-list-ul'}"></i>
                                </span>
                                <span class="audit-export__section-text">
                                    <span class="audit-export__section-name"><spring:message code="audit.export.section.${s}"/></span>
                                    <span class="audit-export__section-hint"><spring:message code="audit.export.section.${s}.hint"/></span>
                                    <span class="audit-export__section-unavailable" hidden><spring:message code="audit.export.dialog.notInFormat"/></span>
                                </span>
                            </label>
                            <%-- Los filtros del registro que se van a aplicar, salvo las fechas, que son las del periodo --%>
                            <c:if test="${s == 'LOG' and view == 'log'}">
                                <c:set var="hasFilters" value="${false}"/>
                                <c:forEach var="p" items="${params}">
                                    <c:if test="${p.key != 'from' and p.key != 'to'}"><c:set var="hasFilters" value="${true}"/></c:if>
                                </c:forEach>
                                <c:if test="${hasFilters}">
                                    <p class="audit-export__filters">
                                        <spring:message code="audit.export.dialog.logFilters"/>
                                        <c:forEach var="p" items="${params}">
                                            <c:if test="${p.key != 'from' and p.key != 'to'}">
                                                <span class="chip">
                                                    <c:choose>
                                                        <c:when test="${p.key == 'actor'}"><c:out value="${p.value}"/></c:when>
                                                        <c:when test="${p.key == 'role'}"><spring:message code="audit.actorRole.${p.value}"/></c:when>
                                                        <c:when test="${p.key == 'module'}"><spring:message code="audit.module.${p.value}"/></c:when>
                                                        <c:otherwise><spring:message code="audit.action.${p.value}"/></c:otherwise>
                                                    </c:choose>
                                                </span>
                                            </c:if>
                                        </c:forEach>
                                        <spring:message code="audit.export.dialog.logOrder"/>
                                    </p>
                                </c:if>
                            </c:if>
                        </li>
                    </c:forEach>
                </ul>
            </fieldset>

            <p class="alert error" role="alert" data-export-error hidden><spring:message code="audit.export.dialog.choose"/></p>
            <p class="audit-export__note">
                <i class="fa-solid fa-user-shield" aria-hidden="true"></i>
                <spring:message code="audit.export.masked"/>
            </p>
        </div>

        <div class="modal__actions">
            <button type="button" class="btn" data-modal-close><spring:message code="common.cancel"/></button>
            <button type="submit" class="btn btn-primary">
                <i class="fa-solid fa-download" aria-hidden="true"></i>
                <spring:message code="audit.export.dialog.submit"/>
            </button>
        </div>

        <input type="hidden" name="view" value="${view}"/>
        <c:if test="${view == 'log'}">
            <c:forEach var="p" items="${params}">
                <c:if test="${p.key != 'from' and p.key != 'to'}">
                    <input type="hidden" name="${p.key}" value="<c:out value='${p.value}'/>"/>
                </c:if>
            </c:forEach>
            <input type="hidden" name="sort" value="${requestScope.sortProperty},${requestScope.sortDirection}"/>
        </c:if>
    </form>
</dialog>
<script src="<c:url value='/resources/scripts/modal.js'/>"></script>
<script src="<c:url value='/resources/scripts/audit/export-dialog.js'/>"></script>
