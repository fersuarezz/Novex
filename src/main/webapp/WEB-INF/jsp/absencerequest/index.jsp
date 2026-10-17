<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<%--
    Pagina de ausencias del empleado: formulario de nueva solicitud (con el saldo de cada tipo)
    y sus solicitudes.

    Modelo esperado:
      absence   AbsenceRequestForm           datos del formulario; solo existe al volver con error
      balances  List<AbsenceBalanceDto>      saldo por tipo: type(), total(), used(), remaining()
      requests  List<AbsenceRequestDto>      solicitudes del empleado, mas recientes primero
      mensajeOk String                       aviso de exito (flash)
      errorKey  String                       clave del mensaje de error; se muestra junto al campo que
                                             lo provoca segun la clave (ver mas abajo)

    Peticiones:
      POST /absencerequest              crear (type, startDate, endDate)
      POST /absencerequest/{id}/cancel  cancelar una solicitud PENDING
--%>
<%-- Cada error se muestra junto a lo que lo provoca --%>
<c:choose>
    <c:when test="${empty errorKey}"/>
    <c:when test="${errorKey == 'error.absencerequest.cannotCancel'}">
        <c:set var="listError" value="${true}"/>
    </c:when>
    <c:when test="${errorKey == 'error.absencerequest.insufficientBalance'}">
        <c:set var="typeError" value="${true}"/>
    </c:when>
    <c:when test="${errorKey.startsWith('error.absencerequest.')}">
        <c:set var="dateError" value="${true}"/>
    </c:when>
    <c:otherwise>
        <c:set var="generalError" value="${true}"/>
    </c:otherwise>
</c:choose>
<%-- Estas tres se guardan como denegadas; las demas no llegan a guardarse --%>
<c:set var="denied" value="${errorKey == 'error.absencerequest.insufficientBalance'
        or errorKey == 'error.absencerequest.existsOverlap'
        or errorKey == 'error.absencerequest.noCoverage'}"/>

<t:layout titleKey="absencerequest.page.title" wide="true">
    <c:if test="${not empty mensajeOk}">
        <t:alert tipo="ok" mensaje="${mensajeOk}" toast="true"/>
    </c:if>

    <div class="page-header">
        <h1><spring:message code="absencerequest.page.title"/></h1>
    </div>

    <div class="absence-layout">

        <%-- Nueva solicitud --%>
        <section id="new-request" class="absence-layout__form">
            <form method="post" action="<c:url value='/absencerequest'/>#new-request" class="card absence-form">
                <h2 class="section-title section-title--card"><spring:message code="absencerequest.form.title"/></h2>
                <p class="muted absence-form__help"><spring:message code="absencerequest.form.help"/></p>

                <fieldset class="form-field">
                    <legend><spring:message code="absencerequest.type"/></legend>
                    <div class="absence-types ${typeError ? 'is-invalid' : ''}">
                        <c:forEach var="balance" items="${balances}" varStatus="st">
                            <label class="absence-type">
                                <input type="radio" name="type" value="${balance.type()}" required
                                    ${absence.type() == balance.type() || (empty absence.type() && st.first) ? 'checked' : ''}/>
                                <span class="absence-type__body">
                                    <strong><spring:message code="absence.type.${balance.type()}"/></strong>
                                    <small>
                                        <spring:message code="absencerequest.balance.remaining"
                                                        arguments="${balance.remaining()},${balance.total()}"/>
                                    </small>
                                    <span class="balance-bar" role="presentation">
                                        <span style="width: ${balance.used() * 100 / balance.total()}%"></span>
                                    </span>
                                </span>
                            </label>
                        </c:forEach>
                    </div>
                </fieldset>
                <c:if test="${typeError}"><t:field-error code="${errorKey}" denied="${denied}"/></c:if>

                <div class="form-row ${dateError ? 'is-invalid' : ''}">
                    <label class="form-field">
                        <spring:message code="absencerequest.startDate"/>
                        <input type="date" id="startDate" name="startDate" value="${absence.startDate()}" required
                               ${dateError ? 'aria-invalid="true"' : ''}/>
                    </label>
                    <label class="form-field">
                        <spring:message code="absencerequest.endDate"/>
                        <input type="date" id="endDate" name="endDate" value="${absence.endDate()}" required
                               ${dateError ? 'aria-invalid="true"' : ''}/>
                    </label>
                </div>
                <c:if test="${dateError}"><t:field-error code="${errorKey}" denied="${denied}"/></c:if>

                <div class="actions absence-actions">
                    <c:if test="${generalError}"><t:field-error code="${errorKey}"/></c:if>
                    <p id="absence-summary" class="muted" hidden
                       data-one="<spring:message code='absencerequest.summary.one'/>"
                       data-many="<spring:message code='absencerequest.summary.many'/>"></p>
                    <button type="submit" class="btn btn-primary"><spring:message code="absencerequest.form.submit"/></button>
                </div>
            </form>
        </section>

        <%-- Mis solicitudes --%>
        <section id="my-requests" class="absence-layout__list">
            <c:if test="${listError}">
                <spring:message code="${errorKey}" var="mensajeError"/>
                <t:alert tipo="error" mensaje="${mensajeError}"/>
            </c:if>

            <spring:message code="absencerequest.list.cancel" var="txtCancel"/>

            <%-- Numero de solicitudes de cada estado, para los filtros --%>
            <c:set var="countPENDING" value="${0}"/>
            <c:set var="countAPPROVED" value="${0}"/>
            <c:set var="countREJECTED" value="${0}"/>
            <c:set var="countCANCELLED" value="${0}"/>
            <c:forEach var="r" items="${requests}">
                <c:choose>
                    <c:when test="${r.status() == 'PENDING'}"><c:set var="countPENDING" value="${countPENDING + 1}"/></c:when>
                    <c:when test="${r.status() == 'APPROVED'}"><c:set var="countAPPROVED" value="${countAPPROVED + 1}"/></c:when>
                    <c:when test="${r.status() == 'REJECTED'}"><c:set var="countREJECTED" value="${countREJECTED + 1}"/></c:when>
                    <c:otherwise><c:set var="countCANCELLED" value="${countCANCELLED + 1}"/></c:otherwise>
                </c:choose>
            </c:forEach>

            <div class="card request-list-card">
                <header class="request-list-card__header">
                    <h2 class="section-title section-title--card"><spring:message code="absencerequest.list.title"/></h2>
                    <c:if test="${not empty requests}">
                        <div class="filter-chips" role="group" aria-label="<spring:message code='absencerequest.filter.label'/>">
                            <button type="button" class="filter-chip" data-filter="ALL" aria-pressed="true">
                                <spring:message code="absencerequest.filter.ALL"/> <span>${requests.size()}</span>
                            </button>
                            <c:forEach var="estado" items="PENDING,APPROVED,REJECTED,CANCELLED">
                                <c:if test="${pageScope['count'.concat(estado)] > 0}">
                                    <button type="button" class="filter-chip filter-chip--${estado}" data-filter="${estado}" aria-pressed="false">
                                        <spring:message code="absencerequest.filter.${estado}"/> <span>${pageScope['count'.concat(estado)]}</span>
                                    </button>
                                </c:if>
                            </c:forEach>
                        </div>
                    </c:if>
                </header>

                <c:choose>
                    <c:when test="${empty requests}">
                        <p class="empty-state">
                            <i class="fa-regular fa-calendar empty-state__icon empty-state__icon--muted" aria-hidden="true"></i>
                            <spring:message code="absencerequest.list.empty"/>
                        </p>
                    </c:when>
                    <c:otherwise>
                        <ul class="request-items">
                            <c:forEach var="r" items="${requests}">
                                <li class="request-item request-item--${r.status()}" data-status="${r.status()}">
                                    <div class="request-item__main">
                                        <span class="request-item__title">
                                            <spring:message code="absence.type.${r.type()}"/>
                                            <span class="request-item__dates"><t:date-range start="${r.startDate()}" end="${r.endDate()}"/></span>
                                        </span>
                                        <span class="cell-secondary">
                                            <spring:message code="absencerequest.list.daysCount" arguments="${r.days()}"/>
                                            <c:if test="${not empty r.createdAt()}">
                                                · <spring:message code="absences.requestedOn"/> <t:date-label value="${r.createdAt().toLocalDate()}"/>
                                            </c:if>
                                            <%-- Quien la resolvio: el sistema (sin aprobador) o un administrador --%>
                                            <c:if test="${r.status() == 'APPROVED' or r.status() == 'REJECTED'}">
                                                · <spring:message code="absencerequest.resolvedBy.${empty r.approverId() ? 'auto' : 'admin'}.${r.status()}"/>
                                            </c:if>
                                        </span>
                                        <t:absence-reason request="${r}"/>
                                    </div>
                                    <div class="request-item__side">
                                        <span class="badge badge-${r.status()}"><spring:message code="absence.status.${r.status()}"/></span>
                                        <c:if test="${r.status() == 'PENDING'}">
                                            <button type="button" class="btn-icon btn-icon--danger"
                                                    data-cancel-url="<c:url value='/absencerequest/${r.id()}/cancel'/>"
                                                    aria-label="${txtCancel}" title="${txtCancel}">
                                                <i class="fa-solid fa-xmark" aria-hidden="true"></i>
                                            </button>
                                        </c:if>
                                    </div>
                                </li>
                            </c:forEach>
                        </ul>
                        <p class="empty-state" data-filter-empty hidden><spring:message code="absencerequest.filter.empty"/></p>
                    </c:otherwise>
                </c:choose>
            </div>
        </section>
    </div>

    <%-- Confirmacion para cancelar: el formulario recibe la URL de la solicitud al abrirse --%>
    <dialog id="cancel-dialog" class="confirm-dialog" aria-labelledby="cancel-dialog-title">
        <form method="post" class="confirm-dialog__body">
            <div class="confirm-dialog__icon" aria-hidden="true"><i class="fa-solid fa-triangle-exclamation"></i></div>
            <div>
                <h2 id="cancel-dialog-title" class="confirm-dialog__title"><spring:message code="absencerequest.cancel.title"/></h2>
                <p class="confirm-dialog__summary" data-summary></p>
                <p class="muted"><spring:message code="absencerequest.cancel.text"/></p>
            </div>
            <div class="confirm-dialog__actions">
                <button type="button" class="btn" data-close-dialog><spring:message code="absencerequest.cancel.keep"/></button>
                <button type="submit" class="btn btn-danger"><spring:message code="absencerequest.cancel.confirm"/></button>
            </div>
        </form>
    </dialog>

    <script src="<c:url value='/resources/scripts/absence/absence-form.js'/>"></script>
    <script src="<c:url value='/resources/scripts/absence/cancel-dialog.js'/>"></script>
    <script src="<c:url value='/resources/scripts/absence/request-filter.js'/>"></script>
</t:layout>
