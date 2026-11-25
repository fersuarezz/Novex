<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<%--
    Registro de un socio: sus datos personales, una contraseña y la aceptación de los términos y condiciones, que se
    leen en un modal desde el enlace de la casilla.
    Solo se registran socios; el personal no tiene registro propio. Se puede entrar sin haber iniciado sesión.

    Modelo esperado:
      today      LocalDate   hoy, tope de la fecha de nacimiento
      invoiceRetentionYears   int   años que se conserva el nombre y NIF de los recibos tras la baja (en los términos)
      error      String      por qué no se ha podido registrar (solo si falla)
      nif, name, surname, email, birthDate, iban, acceptedCommunications   lo escrito, para corregirlo (solo si falla)

    Peticiones:
      POST /register   registrarse; si sale bien, el socio entra y va a su perfil
--%>
<t:layout titleKey="account.register.title" bare="true">
    <section class="form-card auth-card auth-card--wide" aria-labelledby="register-title">
        <h1 id="register-title" class="form-card__title">
            <i class="fa-solid fa-user-plus" aria-hidden="true"></i>
            <spring:message code="account.register.title"/>
        </h1>
        <p class="form-card__help"><spring:message code="account.register.help"/></p>
        <c:if test="${not empty error}">
            <t:alert tipo="error" mensaje="${error}"/>
        </c:if>

        <form method="post" action="<c:url value='/register'/>" class="auth-form">
            <div class="form-grid">
                <label class="form-field">
                    <spring:message code="account.field.name"/>
                    <input type="text" name="name" value="<c:out value='${name}'/>" required maxlength="100" autocomplete="given-name"/>
                </label>
                <label class="form-field">
                    <spring:message code="account.field.surname"/>
                    <input type="text" name="surname" value="<c:out value='${surname}'/>" required maxlength="150" autocomplete="family-name"/>
                </label>
                <label class="form-field">
                    <spring:message code="account.field.nif"/>
                    <input type="text" name="nif" value="<c:out value='${nif}'/>" required pattern="\d{8}[A-Za-z]"
                           maxlength="9" placeholder="12345678A" autocomplete="off"/>
                </label>
                <label class="form-field">
                    <spring:message code="account.field.birthDate"/>
                    <input type="date" name="birthDate" value="${birthDate}" max="${today}" required/>
                </label>
                <label class="form-field form-field--full">
                    <spring:message code="account.field.email"/>
                    <input type="email" name="email" value="<c:out value='${email}'/>" required maxlength="255" autocomplete="email"/>
                </label>
                <label class="form-field form-field--full">
                    <spring:message code="account.field.iban"/>
                    <input type="text" name="iban" value="<c:out value='${iban}'/>" required maxlength="42"
                           placeholder="ES00 0000 0000 0000 0000 0000" autocomplete="off"/>
                </label>
                <label class="form-field">
                    <spring:message code="account.field.password"/>
                    <input type="password" name="password" required minlength="8" autocomplete="new-password"/>
                    <small class="muted"><spring:message code="account.field.password.help"/></small>
                </label>
                <label class="form-field">
                    <spring:message code="account.field.passwordConfirmation"/>
                    <input type="password" name="passwordConfirmation" required minlength="8" autocomplete="new-password"/>
                </label>
            </div>

            <label class="form-field form-check">
                <input type="checkbox" name="acceptedTerms" value="true" required/>
                <span><spring:message code="account.terms.accept"/>
                    <button type="button" class="link-button" data-modal-open="terms-modal"><spring:message code="account.terms.link"/></button></span>
            </label>
            <%-- Opcional y sin marcar de antemano: es un consentimiento aparte de los términos --%>
            <label class="form-field form-check">
                <input type="checkbox" name="acceptedCommunications" value="true" ${acceptedCommunications ? 'checked' : ''}/>
                <span><spring:message code="account.communications.accept"/></span>
                <small class="muted"><spring:message code="account.communications.help"/></small>
            </label>

            <div class="actions actions--right">
                <a class="btn" href="<c:url value='/login'/>"><spring:message code="common.cancel"/></a>
                <button type="submit" class="btn btn-primary"><spring:message code="account.register.submit"/></button>
            </div>
        </form>
    </section>

    <t:modal id="terms-modal" titleKey="account.terms.title" styleClass="modal--wide">
        <jsp:attribute name="actions">
            <button type="button" class="btn btn-primary" data-modal-close autofocus>
                <spring:message code="account.terms.close"/>
            </button>
        </jsp:attribute>
        <jsp:body>
            <t:terms-content/>
        </jsp:body>
    </t:modal>

    <script src="<c:url value='/resources/scripts/modal.js'/>"></script>
</t:layout>
