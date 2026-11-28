<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="a" tagdir="/WEB-INF/tags/audit" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<t:layout titleKey="audit.log.title" wide="${true}">
    <div class="page-header">
        <h1><spring:message code="audit.log.title"/></h1>
        <a:tabs active="log"/>
    </div>
    <p class="page-header__subtitle"><spring:message code="audit.log.subtitle"/></p>

    <c:if test="${invalidRange}">
        <spring:message code="audit.filter.invalidRange" var="txtInvalidRange"/>
        <t:alert tipo="error" mensaje="${txtInvalidRange}"/>
    </c:if>
    <c:if test="${not empty exportErrorKey}">
        <spring:message code="${exportErrorKey}" var="txtExportError"/>
        <t:alert tipo="error" mensaje="${txtExportError}"/>
    </c:if>

    <div class="toolbar">
        <details class="filter-menu" data-dropdown>
            <summary class="btn">
                <i class="fa-solid fa-sliders" aria-hidden="true"></i>
                <spring:message code="audit.filter.apply"/>
                <c:if test="${query.activeCount() > 0}"><span class="filter-menu__count">${query.activeCount()}</span></c:if>
            </summary>

            <form method="get" action="<c:url value='/audit/log'/>" class="filter-menu__panel form-grid"
                  aria-label="<spring:message code='audit.filter.label'/>">
                <input type="hidden" name="size" value="${page.size}"/>
                <input type="hidden" name="sort" value="${sortProperty},${sortDirection}"/>
                <label class="form-field">
                    <spring:message code="audit.filter.from"/>
                    <input type="date" name="from" value="${query.from()}"/>
                </label>
                <label class="form-field">
                    <spring:message code="audit.filter.to"/>
                    <input type="date" name="to" value="${query.to()}"/>
                </label>
                <label class="form-field form-field--full">
                    <spring:message code="audit.filter.actor"/>
                    <select name="actor">
                        <option value=""><spring:message code="audit.filter.all"/></option>
                        <c:forEach var="u" items="${actors}">
                            <option value="${u}" ${query.actor() == u ? 'selected' : ''}>${u}</option>
                        </c:forEach>
                    </select>
                </label>
                <label class="form-field">
                    <spring:message code="audit.filter.role"/>
                    <select name="role">
                        <option value=""><spring:message code="audit.filter.all"/></option>
                        <c:forEach var="r" items="${roles}">
                            <option value="${r}" ${query.role() == r ? 'selected' : ''}><spring:message code="audit.actorRole.${r}"/></option>
                        </c:forEach>
                    </select>
                </label>
                <label class="form-field">
                    <spring:message code="audit.filter.module"/>
                    <select name="module">
                        <option value=""><spring:message code="audit.filter.all"/></option>
                        <c:forEach var="m" items="${modules}">
                            <option value="${m}" ${query.module() == m ? 'selected' : ''}><spring:message code="audit.module.${m}"/></option>
                        </c:forEach>
                    </select>
                </label>
                <label class="form-field form-field--full">
                    <spring:message code="audit.filter.action"/>
                    <select name="action">
                        <option value=""><spring:message code="audit.filter.all"/></option>
                        <c:forEach var="group" items="${actionsByModule}">
                            <optgroup label="<spring:message code='audit.module.${group.key}'/>">
                                <c:forEach var="act" items="${group.value}">
                                    <option value="${act}" ${query.action() == act ? 'selected' : ''}><spring:message code="audit.action.${act}"/></option>
                                </c:forEach>
                            </optgroup>
                        </c:forEach>
                    </select>
                </label>
                <div class="actions actions--between form-field--full">
                    <a class="btn" href="<c:url value='/audit/log'><c:param name='size' value='${page.size}'/></c:url>">
                        <spring:message code="audit.filter.clear"/></a>
                    <button type="submit" class="btn btn-primary"><spring:message code="audit.filter.show"/></button>
                </div>
            </form>
        </details>

        <div class="audit-toolbar__end">
            <span class="audit-count" role="status">
                <spring:message code="audit.log.count" arguments="${page.totalElements}"/>
            </span>
            <button type="button" class="btn btn-primary" data-modal-open="export-modal">
                <i class="fa-solid fa-download" aria-hidden="true"></i>
                <spring:message code="audit.export.button"/>
            </button>
        </div>
    </div>

    <a:active-filters/>

    <div class="table-card">
        <c:choose>
            <c:when test="${empty entries}">
                <p class="empty-state"><spring:message code="audit.log.empty"/></p>
            </c:when>
            <c:otherwise>
                <spring:message code="audit.log.showDetails" var="txtShowDetails"/>
                <table class="data-table audit-table">
                    <thead>
                        <tr>
                            <th scope="col" class="col-toggle"><span class="visually-hidden">${txtShowDetails}</span></th>
                            <a:sort-header property="occurredAt" labelKey="audit.column.occurredAt"/>
                            <a:sort-header property="actor" labelKey="audit.column.actor"/>
                            <th scope="col"><spring:message code="audit.column.roles"/></th>
                            <a:sort-header property="module" labelKey="audit.column.module"/>
                            <a:sort-header property="action" labelKey="audit.column.action"/>
                            <a:sort-header property="entity" labelKey="audit.column.entity"/>
                        </tr>
                    </thead>
                    <tbody>
                        <c:forEach var="e" items="${entries}">
                            <tr>
                                <td class="col-toggle">
                                    <button type="button" class="btn-icon audit-toggle" data-toggle-row
                                            aria-expanded="false" aria-controls="entry-${e.id()}"
                                            aria-label="${txtShowDetails} #${e.id()}">
                                        <i class="fa-solid fa-chevron-right" aria-hidden="true"></i>
                                    </button>
                                </td>
                                <td class="nowrap"><a:timestamp value="${e.occurredAt()}"/></td>
                                <td>
                                    <c:choose>
                                        <c:when test="${e.bySystem()}">
                                            <span class="chip"><i class="fa-solid fa-gear" aria-hidden="true"></i>
                                                <spring:message code="audit.actor.system"/></span>
                                        </c:when>
                                        <c:otherwise><span class="cell-primary"><c:out value="${e.actorName()}"/></span></c:otherwise>
                                    </c:choose>
                                </td>
                                <td>
                                    <c:if test="${not e.bySystem()}">
                                        <span class="chip-group">
                                            <c:forEach var="r" items="${e.actorRoles()}">
                                                <span class="chip"><spring:message code="audit.actorRole.${r}"/></span>
                                            </c:forEach>
                                        </span>
                                    </c:if>
                                </td>
                                <td><span class="audit-module audit-module--${e.module()}"><spring:message code="audit.module.${e.module()}"/></span></td>
                                <td class="audit-action"><spring:message code="audit.action.${e.action()}"/></td>
                                <td class="nowrap">
                                    <spring:message code="audit.entity.${e.entityType()}"/>
                                    <c:if test="${not empty e.entityId()}"><span class="audit-entity-id">#${e.entityId()}</span></c:if>
                                </td>
                            </tr>
                            <tr id="entry-${e.id()}" class="detail-row" hidden>
                                <td colspan="7">
                                    <div class="detail-panel audit-details-panel">
                                        <dl class="detail-grid audit-details">
                                            <div>
                                                <dt class="detail-label"><spring:message code="audit.column.id"/></dt>
                                                <dd class="detail-value">#${e.id()}</dd>
                                            </div>
                                            <c:forEach var="d" items="${e.details()}">
                                                <div>
                                                    <dt class="detail-label"><spring:message code="audit.detail.${d.key}" text="${d.key}"/></dt>
                                                    <dd class="detail-value"><c:out value="${d.value}"/></dd>
                                                </div>
                                            </c:forEach>
                                        </dl>
                                        <c:if test="${empty e.details()}">
                                            <p class="audit-details__empty"><spring:message code="audit.log.noDetails"/></p>
                                        </c:if>
                                    </div>
                                </td>
                            </tr>
                        </c:forEach>
                    </tbody>
                </table>
            </c:otherwise>
        </c:choose>
    </div>

    <c:if test="${page.totalElements > 0}">
        <%-- Dentro de Spring la página empieza en 0; en la URL empieza en 1 (WebConfig) --%>
        <c:url var="prevUrl" value="/audit/log">
            <c:forEach var="p" items="${filterParams}"><c:param name="${p.key}" value="${p.value}"/></c:forEach>
            <c:param name="page" value="${page.number}"/>
            <c:param name="size" value="${page.size}"/>
            <c:param name="sort" value="${sortProperty},${sortDirection}"/>
        </c:url>
        <c:url var="nextUrl" value="/audit/log">
            <c:forEach var="p" items="${filterParams}"><c:param name="${p.key}" value="${p.value}"/></c:forEach>
            <c:param name="page" value="${page.number + 2}"/>
            <c:param name="size" value="${page.size}"/>
            <c:param name="sort" value="${sortProperty},${sortDirection}"/>
        </c:url>

        <nav class="pagination" aria-label="<spring:message code='audit.log.pagination'/>">
            <form method="get" action="<c:url value='/audit/log'/>" class="pagination__size">
                <label for="size"><spring:message code="audit.log.pageSize"/></label>
                <%-- No se envía page: al cambiar el tamaño se vuelve a la primera página --%>
                <c:forEach var="p" items="${filterParams}">
                    <input type="hidden" name="${p.key}" value="<c:out value='${p.value}'/>"/>
                </c:forEach>
                <input type="hidden" name="sort" value="${sortProperty},${sortDirection}"/>
                <select id="size" name="size" onchange="this.form.submit()">
                    <c:forEach var="s" items="${pageSizes}">
                        <option value="${s}" ${s == page.size ? 'selected' : ''}>${s}</option>
                    </c:forEach>
                </select>
            </form>

            <div class="pagination__nav">
                <c:choose>
                    <c:when test="${page.hasPrevious()}">
                        <a class="btn btn-sm" href="${prevUrl}" rel="prev"><i class="fa-solid fa-chevron-left" aria-hidden="true"></i> <spring:message code="audit.log.previous"/></a>
                    </c:when>
                    <c:otherwise>
                        <span class="btn btn-sm" aria-disabled="true"><i class="fa-solid fa-chevron-left" aria-hidden="true"></i> <spring:message code="audit.log.previous"/></span>
                    </c:otherwise>
                </c:choose>

                <span class="pagination__status">
                    <spring:message code="audit.log.pageOf" arguments="${page.number + 1},${page.totalPages}"/>
                </span>

                <c:choose>
                    <c:when test="${page.hasNext()}">
                        <a class="btn btn-sm" href="${nextUrl}" rel="next"><spring:message code="audit.log.next"/> <i class="fa-solid fa-chevron-right" aria-hidden="true"></i></a>
                    </c:when>
                    <c:otherwise>
                        <span class="btn btn-sm" aria-disabled="true"><spring:message code="audit.log.next"/> <i class="fa-solid fa-chevron-right" aria-hidden="true"></i></span>
                    </c:otherwise>
                </c:choose>
            </div>
        </nav>
    </c:if>

    <a:export-dialog/>

    <script src="<c:url value='/resources/scripts/expandable-rows.js'/>"></script>
    <script src="<c:url value='/resources/scripts/audit/dropdowns.js'/>"></script>
</t:layout>
