<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<%--
    Mi perfil: el socio ve sus datos personales (con su origen y finalidad), los rectifica, se opone a la publicidad y
    puede darse de baja.

    Modelo esperado:
      profile       ClientProfileDto   sus datos (o lo que acaba de escribir, si no se han podido guardar)
      today         LocalDate          hoy, tope de la fecha de nacimiento
      invoiceRetentionYears int        años que se conserva el nombre y NIF de los recibos tras la baja
      error         String             por qué no se han podido guardar los datos
      mensajeOk     String             aviso de datos guardados o de registro hecho (flash)
      mensajeError  String             por qué no se ha podido dar de baja (flash)

    Peticiones:
      POST /my-profile          guardar los datos
      GET  /my-profile/report   PDF con sus datos y cómo se usan
      POST /my-profile/delete   darse de baja (el modal pide confirmación)
--%>
<t:layout titleKey="account.profile.title">
    <c:if test="${not empty mensajeOk}">
        <t:alert tipo="ok" mensaje="${mensajeOk}" toast="true"/>
    </c:if>
    <c:if test="${not empty mensajeError}">
        <t:alert tipo="error" mensaje="${mensajeError}" toast="true"/>
    </c:if>

    <div class="page-header">
        <h1><spring:message code="account.profile.title"/></h1>
    </div>

    <div class="devtools-cards">
        <section class="form-card" aria-labelledby="profile-data-title">
            <h2 id="profile-data-title" class="form-card__title">
                <i class="fa-solid fa-id-card" aria-hidden="true"></i>
                <spring:message code="account.profile.data"/>
            </h2>
            <p class="form-card__help"><spring:message code="account.profile.data.help"/></p>
            <c:if test="${not empty error}">
                <t:alert tipo="error" mensaje="${error}"/>
            </c:if>
            <form method="post" action="<c:url value='/my-profile'/>">
                <div class="form-grid">
                    <label class="form-field">
                        <spring:message code="account.field.name"/>
                        <input type="text" name="name" value="<c:out value='${profile.name()}'/>" required maxlength="100"/>
                    </label>
                    <label class="form-field">
                        <spring:message code="account.field.surname"/>
                        <input type="text" name="surname" value="<c:out value='${profile.surname()}'/>" required maxlength="150"/>
                    </label>
                    <label class="form-field">
                        <spring:message code="account.field.nif"/>
                        <input type="text" name="nif" value="<c:out value='${profile.nif()}'/>" required pattern="\d{8}[A-Za-z]" maxlength="9"/>
                    </label>
                    <label class="form-field">
                        <spring:message code="account.field.birthDate"/>
                        <input type="date" name="birthDate" value="${profile.birthDate()}" max="${today}" required/>
                    </label>
                    <label class="form-field form-field--full">
                        <spring:message code="account.field.email"/>
                        <input type="email" name="email" value="<c:out value='${profile.email()}'/>" required maxlength="255"/>
                    </label>
                    <label class="form-field form-field--full">
                        <spring:message code="account.field.iban"/>
                        <input type="text" name="iban" value="<c:out value='${profile.iban()}'/>" required maxlength="42"/>
                    </label>
                    <%-- Se puede retirar cuando se quiera: es el derecho de oposición --%>
                    <label class="form-field form-field--full form-check">
                        <input type="checkbox" name="acceptsCommunications" value="true" ${profile.acceptsCommunications() ? 'checked' : ''}/>
                        <span><spring:message code="account.communications.accept"/></span>
                        <small class="muted"><spring:message code="account.communications.help"/></small>
                    </label>
                </div>
                <div class="actions actions--right">
                    <button type="submit" class="btn btn-primary"><spring:message code="account.profile.save"/></button>
                </div>
            </form>
        </section>

        <section class="form-card" aria-labelledby="profile-usage-title">
            <h2 id="profile-usage-title" class="form-card__title">
                <i class="fa-solid fa-circle-info" aria-hidden="true"></i>
                <spring:message code="account.usage.title"/>
            </h2>
            <p class="form-card__help"><spring:message code="account.usage.help"/></p>
            <div class="actions actions--right">
                <a class="btn btn-primary" href="<c:url value='/my-profile/report'/>">
                    <i class="fa-solid fa-file-pdf" aria-hidden="true"></i>
                    <spring:message code="account.report.button"/>
                </a>
            </div>
            <p class="muted">
                <spring:message code="${profile.acceptsCommunications() ? 'account.usage.marketing.on' : 'account.usage.marketing.off'}"/>
            </p>
        </section>

        <section class="form-card" aria-labelledby="profile-delete-title">
            <h2 id="profile-delete-title" class="form-card__title">
                <i class="fa-solid fa-user-slash" aria-hidden="true"></i>
                <spring:message code="account.delete.title"/>
            </h2>
            <p class="form-card__help"><spring:message code="account.delete.help" arguments="${invoiceRetentionYears}"/></p>
            <div class="actions actions--right">
                <button type="button" class="btn btn-danger" data-modal-open="delete-account-modal">
                    <spring:message code="account.delete.button"/>
                </button>
            </div>
        </section>
    </div>

    <form id="delete-account-form" method="post" action="<c:url value='/my-profile/delete'/>"></form>
    <t:modal id="delete-account-modal" titleKey="account.delete.title">
        <jsp:attribute name="actions">
            <button type="button" class="btn" data-modal-close autofocus><spring:message code="common.cancel"/></button>
            <button type="submit" form="delete-account-form" class="btn btn-danger">
                <spring:message code="account.delete.confirm"/>
            </button>
        </jsp:attribute>
        <jsp:body>
            <p><spring:message code="account.delete.warning"/></p>
        </jsp:body>
    </t:modal>

    <script src="<c:url value='/resources/scripts/modal.js'/>"></script>
</t:layout>
