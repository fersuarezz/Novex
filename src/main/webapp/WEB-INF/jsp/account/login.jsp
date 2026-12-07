<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<%--
    Inicio de sesión de socios y auditores externos, con su correo y su contraseña. Se puede entrar sin haber
    iniciado sesión.

    Modelo esperado:
      error      String   por qué no se ha podido entrar (solo si falla)
      email      String   el correo escrito, para no volver a pedirlo
      mensajeOk  String   aviso de baja hecha (flash)

    Peticiones:
      POST /login      entrar
      GET  /register   crear una cuenta de socio
--%>
<t:layout titleKey="account.login.title" bare="true">
    <c:if test="${not empty mensajeOk}">
        <t:alert tipo="ok" mensaje="${mensajeOk}" toast="true"/>
    </c:if>

    <section class="form-card auth-card" aria-labelledby="login-title">
        <h1 id="login-title" class="form-card__title">
            <i class="fa-solid fa-right-to-bracket" aria-hidden="true"></i>
            <spring:message code="account.login.title"/>
        </h1>
        <c:if test="${not empty error}">
            <t:alert tipo="error" mensaje="${error}"/>
        </c:if>
        <form method="post" action="<c:url value='/login'/>" class="auth-form">
            <label class="form-field">
                <spring:message code="account.field.email"/>
                <input type="email" name="email" value="<c:out value='${email}'/>" required autofocus autocomplete="username"/>
            </label>
            <label class="form-field">
                <spring:message code="account.field.password"/>
                <input type="password" name="password" required autocomplete="current-password"/>
            </label>
            <div class="actions actions--right">
                <button type="submit" class="btn btn-primary"><spring:message code="account.login.submit"/></button>
            </div>
        </form>
        <p class="form-card__help auth-card__footer">
            <spring:message code="account.login.noAccount"/>
            <a href="<c:url value='/register'/>"><spring:message code="account.register.cta"/></a>
        </p>
        <c:if test="${devToolsEnabled}">
            <p class="form-card__help auth-card__footer">
                <a href="<c:url value='/dev-tools/database'/>"><i class="fa-solid fa-screwdriver-wrench" aria-hidden="true"></i>
                    <spring:message code="account.login.devtools"/></a>
            </p>
        </c:if>
    </section>
</t:layout>
