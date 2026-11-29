<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<%--
    Vista «Empresa externa»: alquileres de instalaciones a empresas y revisión de sus fianzas.

    Modelo esperado:
      rentals            List<RentalDto>            todos los alquileres, del día más lejano al más antiguo
      today              LocalDate                  hoy, para saber qué fianzas se pueden revisar
      mensajeOk          String                     aviso de éxito (flash)
      mensajeError       String                     por qué no se ha podido revisar la fianza (flash)

    Peticiones:
      POST /rentals/{id}/deposit   revisar la fianza: returned (lo que se devuelve; el resto se descuenta)
--%>
<t:layout titleKey="rental.list.title" wide="true">
    <c:if test="${not empty mensajeOk}">
        <t:alert tipo="ok" mensaje="${mensajeOk}" toast="true"/>
    </c:if>
    <c:if test="${not empty mensajeError}">
        <t:alert tipo="error" mensaje="${mensajeError}" toast="true"/>
    </c:if>

    <div class="page-header">
        <h1><spring:message code="rental.list.title"/></h1>
        <a class="btn btn-primary" href="<c:url value='/rentals/new'/>"><spring:message code="rental.new"/></a>
    </div>

    <c:choose>
        <c:when test="${empty rentals}">
            <div class="card empty-state"><spring:message code="rental.list.empty"/></div>
        </c:when>
        <c:otherwise>
            <div class="table-card">
                <table class="data-table rental-table">
                    <thead>
                        <tr>
                            <th><spring:message code="rental.date"/></th>
                            <th><spring:message code="rental.company"/></th>
                            <th class="col-price"><spring:message code="rental.paid"/></th>
                            <th><spring:message code="rental.status"/></th>
                            <th><spring:message code="rental.deposit"/></th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:forEach var="r" items="${rentals}">
                            <c:set var="deposit" value="${r.depositStatus(today)}"/>
                            <tr>
                                <td>
                                    <span class="cell-primary"><t:date-label value="${r.date()}"/></span>
                                    <span class="cell-secondary"><c:out value="${r.facilityName()}"/></span>
                                </td>
                                <td>
                                    <span class="cell-primary"><c:out value="${r.companyName()}"/></span>
                                    <span class="cell-secondary"><c:out value="${r.companyCif()}"/> &middot; <c:out value="${r.companyEmail()}"/></span>
                                </td>
                                <td class="col-price">
                                    <span class="cell-primary"><t:money value="${r.total()}"/></span>
                                    <c:if test="${not empty r.refunded()}">
                                        <c:set var="refunded"><t:money value="${r.refunded()}"/></c:set>
                                        <span class="cell-secondary"><spring:message code="rental.refunded" arguments="${refunded}" argumentSeparator=";"/></span>
                                    </c:if>
                                </td>
                                <td>
                                    <c:set var="state" value="${r.state(today)}"/>
                                    <span class="badge badge-${state}"><spring:message code="rental.status.${state}"/></span>
                                </td>
                                <td>
                                    <c:choose>
                                        <c:when test="${r.canResolveDeposit(today)}">
                                            <button type="button" class="btn btn-sm" data-deposit-open
                                                    data-action="<c:url value='/rentals/${r.id()}/deposit'/>"
                                                    data-deposit="${r.deposit()}"
                                                    data-company="<c:out value='${r.companyName()}'/>">
                                                <spring:message code="rental.deposit.review"/>
                                            </button>
                                        </c:when>
                                        <c:otherwise>
                                            <span class="badge badge-deposit-${deposit}"><spring:message code="rental.deposit.${deposit}"/></span>
                                        </c:otherwise>
                                    </c:choose>
                                </td>
                            </tr>
                        </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>

    <%-- Revisión de la fianza: rentals/list.js pone el alquiler elegido --%>
    <dialog id="deposit-modal" class="modal" aria-labelledby="deposit-modal-title">
        <form method="post" class="deposit-form">
            <div class="modal__header">
                <h2 id="deposit-modal-title" class="modal__title"><spring:message code="rental.deposit.review"/></h2>
                <spring:message code="common.close" var="txtClose" htmlEscape="true"/>
                <button type="button" class="btn-icon" data-modal-close aria-label="${txtClose}" title="${txtClose}">
                    <i class="fa-solid fa-xmark" aria-hidden="true"></i>
                </button>
            </div>
            <div class="modal__body">
                <p data-deposit-intro data-template="<spring:message code='rental.deposit.intro' htmlEscape='true'/>"></p>
                <label class="form-field">
                    <spring:message code="rental.deposit.returnedAmount"/>
                    <input type="number" name="returned" min="0" step="0.01" inputmode="decimal" required data-deposit-returned>
                </label>
            </div>
            <div class="modal__actions">
                <button type="button" class="btn" data-modal-close>
                    <spring:message code="common.cancel"/>
                </button>
                <button type="submit" class="btn btn-primary">
                    <spring:message code="common.confirm"/>
                </button>
            </div>
        </form>
    </dialog>


    <script src="<c:url value='/resources/scripts/modal.js'/>"></script>
    <script src="<c:url value='/resources/scripts/rentals/list.js'/>"></script>
</t:layout>
