<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>

<%--
    Compra de bonos: el cliente va añadiendo bonos al pack y los paga todos juntos.

    Modelo esperado:
      facilityTypes  List<FacilityTypeDto>  tipos de instalación que se usan con bono
      passTypes      List<PassTypeDto>      tipos de bono: usos y precio base

    El pack vive en el navegador (passes/buy.js), que pide a la API:
      POST /api/passes/price  precio desglosado del pack, sin comprar nada
      POST /api/passes        compra del pack en un único pago
--%>
<t:layout titleKey="pass.new.title">
    <div class="page-header">
        <h1><spring:message code="pass.new.title"/></h1>
    </div>

    <spring:message code="pass.remove" var="txtRemove" htmlEscape="true"/>

    <div class="pass-form" id="pass-buy"
         data-price-url="<c:url value='/api/passes/price'/>"
         data-buy-url="<c:url value='/api/passes'/>"
         data-list-url="<c:url value='/passes'/>"
         data-remove-label="${txtRemove}"
         data-error-msg="<spring:message code='error.unexpected' htmlEscape='true'/>">

        <section class="form-card" aria-labelledby="pass-add-title">
            <h2 id="pass-add-title" class="form-card__title">
                <i class="fa-solid fa-ticket-simple" aria-hidden="true"></i>
                <spring:message code="pass.new.add.title"/>
            </h2>
            <div class="form-grid">
                <label class="form-field">
                    <spring:message code="pass.facilityType"/>
                    <select name="facilityType" required>
                        <c:forEach var="tipo" items="${facilityTypes}">
                            <option value="${tipo.name()}"><spring:message code="facility.${tipo.name()}" text="${tipo.name()}"/></option>
                        </c:forEach>
                    </select>
                </label>
                <label class="form-field">
                    <spring:message code="pass.type"/>
                    <select name="uses" required>
                        <c:forEach var="tipo" items="${passTypes}">
                            <option value="${tipo.uses()}" data-label="<spring:message code='pass.uses' arguments='${tipo.uses()}' htmlEscape='true'/>">
                                <spring:message code="pass.uses" arguments="${tipo.uses()}"/> &middot;
                                <fmt:formatNumber value="${tipo.basePrice()}" minFractionDigits="2" maxFractionDigits="2"/> &euro;
                            </option>
                        </c:forEach>
                    </select>
                </label>
            </div>
            <div class="actions actions--right">
                <button type="button" class="btn" data-add ${empty facilityTypes or empty passTypes ? 'disabled' : ''}>
                    <i class="fa-solid fa-plus" aria-hidden="true"></i>
                    <spring:message code="pass.add"/>
                </button>
            </div>
        </section>

        <section class="form-card" aria-labelledby="pass-cart-title">
            <h2 id="pass-cart-title" class="form-card__title">
                <i class="fa-solid fa-basket-shopping" aria-hidden="true"></i>
                <spring:message code="pass.new.cart.title"/>
            </h2>
            <p class="muted-note" data-cart-empty><spring:message code="pass.new.cart.empty"/></p>
            <table class="data-table" data-cart hidden>
                <thead>
                    <tr>
                        <th><spring:message code="pass.facilityType"/></th>
                        <th><spring:message code="pass.type"/></th>
                        <th class="col-price"><spring:message code="pass.price"/></th>
                        <th class="col-actions"></th>
                    </tr>
                </thead>
                <tbody></tbody>
            </table>

            <dl class="price-summary" data-summary hidden>
                <dt><spring:message code="pass.subtotal"/></dt>
                <dd data-subtotal></dd>
                <%-- buy.js inserta aquí una fila por descuento --%>
                <dt class="price-summary__total"><spring:message code="pass.total"/></dt>
                <dd class="price-summary__total" data-total></dd>
            </dl>
        </section>

        <div class="actions actions--right form-actions-bar">
            <a class="btn" href="<c:url value='/passes'/>"><spring:message code="common.cancel"/></a>
            <button type="button" class="btn btn-primary" data-pay disabled>
                <i class="fa-solid fa-credit-card" aria-hidden="true"></i>
                <spring:message code="pass.pay"/>
            </button>
        </div>
    </div>

    <script src="<c:url value='/resources/scripts/passes/buy.js'/>"></script>
</t:layout>
