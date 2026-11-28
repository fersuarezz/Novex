<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>

<%--
    Cuentas de los auditores externos (solo administradores).

    Modelo esperado:
      accounts    List<AuditorAccountDto>   las cuentas, caducadas incluidas
      today       LocalDate                 para saber cuáles han caducado
      form        NewAuditorAccountDto      con lo que empieza la ventana de la cuenta
      formId      Long                      la cuenta que se estaba editando (nulo si era nueva)
      formError   String                    por qué no se ha podido guardar: la ventana se abre sola
      issued      IssuedAuditorAccount      contraseña recién generada (flash)
      ok, error   String                    resultado de la última acción (flash)

    Peticiones:
      POST /auditors                  crear una cuenta
      POST /auditors/{id}             editarla
      POST /auditors/{id}/password    generarle una contraseña nueva
      POST /auditors/{id}/delete      eliminarla
--%>
<t:layout titleKey="auditor.list.title">
    <c:url var="createUrl" value="/auditors"/>
    <c:set var="editing" value="${not empty formId}"/>
    <c:set var="formUrl" value="${createUrl}"/>
    <c:if test="${editing}"><c:url var="formUrl" value="/auditors/${formId}"/></c:if>
    <%-- Al editar, una caducidad ya pasada se puede dejar como está --%>
    <c:set var="minDate" value="${editing && form.expiresOn() != null && form.expiresOn().isBefore(today) ? form.expiresOn() : today}"/>

    <div class="page-header">
        <h1><spring:message code="auditor.list.title"/></h1>
        <button type="button" class="btn btn-primary" data-auditor-new>
            <i class="fa-solid fa-plus" aria-hidden="true"></i> <spring:message code="auditor.new"/>
        </button>
    </div>
    <p class="page-header__subtitle"><spring:message code="auditor.list.help"/></p>

    <c:if test="${not empty ok}">
        <t:alert tipo="ok" mensaje="${ok}" toast="true"/>
    </c:if>
    <c:if test="${not empty error}">
        <t:alert tipo="error" mensaje="${error}"/>
    </c:if>

    <div class="table-card">
    <c:choose>
        <c:when test="${empty accounts}">
            <div class="empty-state auditor-empty">
                <i class="fa-solid fa-user-shield empty-state__icon empty-state__icon--muted" aria-hidden="true"></i>
                <p><spring:message code="auditor.list.empty"/></p>
                <button type="button" class="btn" data-auditor-new><spring:message code="auditor.new"/></button>
            </div>
        </c:when>
        <c:otherwise>
            <table class="data-table auditor-table">
                <thead>
                    <tr>
                        <th><spring:message code="auditor.field.auditor"/></th>
                        <th><spring:message code="account.field.nif"/></th>
                        <th><spring:message code="auditor.field.expiresOn"/></th>
                        <th><spring:message code="auditor.field.status"/></th>
                        <th class="col-actions"><span class="visually-hidden"><spring:message code="auditor.field.actions"/></span></th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="a" items="${accounts}">
                        <c:set var="expired" value="${a.expiredOn(today)}"/>
                        <c:set var="status" value="${expired ? 'EXPIRED' : (a.hasPassword() ? 'ACTIVE' : 'NO_PASSWORD')}"/>
                        <c:set var="fullName" value="${a.name()} ${a.surname()}"/>
                        <c:set var="days" value="${a.daysLeftOn(today)}"/>
                        <tr>
                            <td>
                                <div class="auditor-person">
                                    <span class="avatar avatar--lg" aria-hidden="true"><c:out value="${fn:toUpperCase(fn:substring(a.name(), 0, 1))}${fn:toUpperCase(fn:substring(a.surname(), 0, 1))}"/></span>
                                    <div>
                                        <span class="cell-primary"><c:out value="${fullName}"/></span>
                                        <span class="cell-secondary"><c:out value="${a.email()}"/></span>
                                    </div>
                                </div>
                            </td>
                            <td><c:out value="${a.nif()}"/></td>
                            <td class="nowrap">
                                <t:date-label value="${a.expiresOn()}"/>
                                <c:if test="${not expired}">
                                    <span class="cell-secondary">
                                        <c:choose>
                                            <c:when test="${days == 0}"><spring:message code="auditor.expiry.today"/></c:when>
                                            <c:when test="${days == 1}"><spring:message code="auditor.expiry.oneDay"/></c:when>
                                            <c:otherwise><spring:message code="auditor.expiry.days" arguments="${days}"/></c:otherwise>
                                        </c:choose>
                                    </span>
                                </c:if>
                            </td>
                            <td><span class="badge badge-auditor-${status}"><spring:message code="auditor.status.${status}"/></span></td>
                            <td class="col-actions">
                                <spring:message code="auditor.action.edit" var="txtEdit" htmlEscape="true">
                                    <spring:argument value="${fullName}"/>
                                </spring:message>
                                <button type="button" class="btn-icon" data-auditor-edit
                                        data-action="<c:url value='/auditors/${a.userId()}'/>"
                                        data-name="<c:out value='${a.name()}'/>"
                                        data-surname="<c:out value='${a.surname()}'/>"
                                        data-email="<c:out value='${a.email()}'/>"
                                        data-nif="<c:out value='${a.nif()}'/>"
                                        data-expires-on="${a.expiresOn()}"
                                        aria-label="${txtEdit}" title="${txtEdit}">
                                    <i class="fa-solid fa-pen" aria-hidden="true"></i>
                                </button>

                                <c:choose>
                                    <c:when test="${expired}">
                                        <spring:message code="auditor.action.password.expired" var="txtPassword" htmlEscape="true"/>
                                    </c:when>
                                    <c:otherwise>
                                        <spring:message code="auditor.action.password" var="txtPassword" htmlEscape="true">
                                            <spring:argument value="${fullName}"/>
                                        </spring:message>
                                    </c:otherwise>
                                </c:choose>
                                <form method="post" action="<c:url value='/auditors/${a.userId()}/password'/>"
                                      data-confirm="<spring:message code='auditor.password.confirm' htmlEscape='true'><spring:argument value='${fullName}'/></spring:message>"
                                      data-confirm-title="<spring:message code='auditor.password.confirm.title' htmlEscape='true'/>"
                                      data-confirm-accept="<spring:message code='auditor.password.confirm.accept' htmlEscape='true'/>">
                                    <button type="submit" class="btn-icon" aria-label="${txtPassword}" title="${txtPassword}"
                                            ${expired ? 'disabled' : ''}>
                                        <i class="fa-solid fa-key" aria-hidden="true"></i>
                                    </button>
                                </form>

                                <spring:message code="auditor.action.delete" var="txtDelete" htmlEscape="true">
                                    <spring:argument value="${fullName}"/>
                                </spring:message>
                                <form method="post" action="<c:url value='/auditors/${a.userId()}/delete'/>" data-destructive
                                      data-confirm="<spring:message code='auditor.delete.confirm' htmlEscape='true'><spring:argument value='${fullName}'/></spring:message>"
                                      data-confirm-title="<spring:message code='auditor.delete.confirm.title' htmlEscape='true'/>"
                                      data-confirm-accept="<spring:message code='auditor.delete.confirm.accept' htmlEscape='true'/>">
                                    <button type="submit" class="btn-icon btn-icon--danger"
                                            aria-label="${txtDelete}" title="${txtDelete}">
                                        <i class="fa-solid fa-trash" aria-hidden="true"></i>
                                    </button>
                                </form>
                            </td>
                        </tr>
                    </c:forEach>
                </tbody>
            </table>
        </c:otherwise>
    </c:choose>
    </div>

    <%-- Alta y edición --%>
    <spring:message code="common.close" var="txtClose" htmlEscape="true"/>
    <dialog id="auditor-modal" class="modal auditor-form" aria-labelledby="auditor-modal-title"
            data-modal-persistent ${not empty formError ? 'data-open-on-load' : ''}>
        <form method="post" action="${formUrl}" data-create-action="${createUrl}" data-today="${today}">
            <div class="modal__header">
                <h2 id="auditor-modal-title" class="modal__title"
                    data-create-text="<spring:message code='auditor.form.create.title' htmlEscape='true'/>"
                    data-edit-text="<spring:message code='auditor.form.edit.title' htmlEscape='true'/>">
                    <spring:message code="${editing ? 'auditor.form.edit.title' : 'auditor.form.create.title'}"/>
                </h2>
                <button type="button" class="btn-icon" data-modal-close aria-label="${txtClose}" title="${txtClose}">
                    <i class="fa-solid fa-xmark" aria-hidden="true"></i>
                </button>
            </div>
            <div class="modal__body">
                <c:if test="${not empty formError}">
                    <t:alert tipo="error" mensaje="${formError}"/>
                </c:if>
                <fieldset>
                    <legend><spring:message code="auditor.form.person"/></legend>
                    <div class="form-grid">
                        <label class="form-field">
                            <spring:message code="account.field.name"/>
                            <input type="text" name="name" maxlength="100" required autocomplete="off"
                                   value="<c:out value='${form.name()}'/>">
                        </label>
                        <label class="form-field">
                            <spring:message code="account.field.surname"/>
                            <input type="text" name="surname" maxlength="150" required autocomplete="off"
                                   value="<c:out value='${form.surname()}'/>">
                        </label>
                        <label class="form-field">
                            <spring:message code="account.field.nif"/>
                            <input type="text" name="nif" maxlength="16" required autocomplete="off"
                                   value="<c:out value='${form.nif()}'/>">
                        </label>
                        <label class="form-field">
                            <spring:message code="account.field.email"/>
                            <input type="email" name="email" maxlength="255" required autocomplete="off"
                                   value="<c:out value='${form.email()}'/>">
                        </label>
                    </div>
                </fieldset>
                <fieldset>
                    <legend><spring:message code="auditor.form.access"/></legend>
                    <div class="auditor-form__expiry">
                        <label class="form-field">
                            <spring:message code="auditor.field.expiresOn"/>
                            <input type="date" name="expiresOn" min="${minDate}" required value="${form.expiresOn()}">
                        </label>
                        <div class="auditor-form__presets" role="group"
                             aria-label="<spring:message code='auditor.form.expiry.presets' htmlEscape='true'/>">
                            <button type="button" class="btn" data-months="1"><spring:message code="auditor.form.expiry.month"/></button>
                            <button type="button" class="btn" data-months="3"><spring:message code="auditor.form.expiry.quarter"/></button>
                            <button type="button" class="btn" data-months="12"><spring:message code="auditor.form.expiry.year"/></button>
                        </div>
                    </div>
                    <p class="auditor-form__help">
                        <spring:message code="auditor.form.expiry.help"/>
                        <span data-create-only ${editing ? 'hidden' : ''}><spring:message code="auditor.form.create.note"/></span>
                        <span data-edit-only ${editing ? '' : 'hidden'}><spring:message code="auditor.form.edit.note"/></span>
                    </p>
                </fieldset>
            </div>
            <div class="modal__actions">
                <button type="button" class="btn" data-modal-close><spring:message code="common.cancel"/></button>
                <button type="submit" class="btn btn-primary" data-submit
                        data-create-text="<spring:message code='auditor.form.create.submit' htmlEscape='true'/>"
                        data-edit-text="<spring:message code='auditor.form.edit.submit' htmlEscape='true'/>">
                    <spring:message code="${editing ? 'auditor.form.edit.submit' : 'auditor.form.create.submit'}"/>
                </button>
            </div>
        </form>
    </dialog>

    <%-- Datos de acceso recién generados: solo se muestran ahora --%>
    <c:if test="${not empty issued}">
        <c:url var="loginUrl" value="/login"/>
        <spring:message code="auditor.issued.link" var="lblLink"/>
        <spring:message code="account.field.email" var="lblEmail"/>
        <spring:message code="account.field.password" var="lblPassword"/>
        <spring:message code="auditor.field.expiresOn" var="lblExpiry"/>
        <dialog id="issued-modal" class="modal issued-account" aria-labelledby="issued-title"
                data-modal-persistent data-open-on-load
                data-copied="<spring:message code='auditor.issued.copied' htmlEscape='true'/>"
                data-copy-failed="<spring:message code='auditor.issued.copyFailed' htmlEscape='true'/>">
            <div class="modal__body">
                <div class="issued-account__hero">
                    <span class="issued-account__icon"><i class="fa-solid fa-check" aria-hidden="true"></i></span>
                    <h2 id="issued-title"><spring:message code="${issued.passwordReset() ? 'auditor.issued.reset' : 'auditor.issued.created'}"/></h2>
                    <p><c:out value="${issued.name()} ${issued.surname()}"/></p>
                </div>
                <ul class="issued-account__list">
                    <c:forTokens var="field" items="link,email,password,expiry" delims=",">
                        <c:set var="label" value="${field == 'link' ? lblLink : field == 'email' ? lblEmail : field == 'password' ? lblPassword : lblExpiry}"/>
                        <li>
                            <div class="issued-account__item">
                                <span class="issued-account__label"><c:out value="${label}"/></span>
                                <span class="issued-account__value ${field == 'password' ? 'issued-account__value--password' : ''}"
                                      data-copy-label="<c:out value='${label}'/>" ${field == 'link' ? 'data-absolute-url' : ''}>
                                    <c:choose>
                                        <c:when test="${field == 'link'}"><c:out value="${loginUrl}"/></c:when>
                                        <c:when test="${field == 'email'}"><c:out value="${issued.email()}"/></c:when>
                                        <c:when test="${field == 'password'}"><c:out value="${issued.password()}"/></c:when>
                                        <c:otherwise><t:date-label value="${issued.expiresOn()}"/></c:otherwise>
                                    </c:choose>
                                </span>
                            </div>
                            <spring:message code="auditor.issued.copyOne" var="txtCopy" htmlEscape="true">
                                <spring:argument value="${fn:toLowerCase(label)}"/>
                            </spring:message>
                            <button type="button" class="btn-icon" data-copy-one aria-label="${txtCopy}" title="${txtCopy}">
                                <i class="fa-regular fa-copy" aria-hidden="true"></i>
                            </button>
                        </li>
                    </c:forTokens>
                </ul>
                <p class="issued-account__note"><spring:message code="auditor.issued.help"/></p>
                <p class="issued-account__result" data-copy-result aria-live="polite"></p>
            </div>
            <div class="modal__actions">
                <button type="button" class="btn" data-modal-close><spring:message code="auditor.issued.done"/></button>
                <button type="button" class="btn btn-primary" data-copy-all autofocus>
                    <i class="fa-regular fa-copy" aria-hidden="true"></i> <spring:message code="auditor.issued.copy"/>
                </button>
            </div>
        </dialog>
    </c:if>

    <t:modal id="confirm-modal" titleKey="modal.confirm.title">
        <jsp:attribute name="actions">
            <button type="submit" class="btn" value="cancel" autofocus><spring:message code="common.cancel"/></button>
            <button type="submit" class="btn btn-primary" value="accept" data-accept></button>
        </jsp:attribute>
        <jsp:body>
            <p data-modal-message></p>
        </jsp:body>
    </t:modal>

    <script src="<c:url value='/resources/scripts/modal.js'/>"></script>
    <script src="<c:url value='/resources/scripts/auditors/accounts.js'/>"></script>
</t:layout>
