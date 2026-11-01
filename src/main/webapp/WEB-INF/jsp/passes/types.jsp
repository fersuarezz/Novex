<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<%--
    Gestión de los tipos de bono (administrador): cada fila se edita en el sitio y la última sirve para añadir uno nuevo.

    Modelo esperado:
      passTypes  List<PassTypeDto>  tipos de bono, de menos a más usos
      mensajeOk  String             aviso de éxito (flash)
      error      String             aviso de error (flash)

    Los cambios de una fila se guardan al pulsar Enter o salir del campo, y el borrado pide confirmación (passes/types.js):
      PUT    /api/pass-types/{id}  usos y precio del tipo de bono
      DELETE /api/pass-types/{id}  elimina el tipo de bono
--%>
<t:layout titleKey="pass.types.title">
    <c:if test="${not empty mensajeOk}">
        <t:alert tipo="ok" mensaje="${mensajeOk}" toast="true"/>
    </c:if>

    <div class="page-header">
        <h1><spring:message code="pass.types.title"/></h1>
    </div>

    <c:if test="${not empty error}">
        <t:alert tipo="error" mensaje="${error}"/>
    </c:if>

    <spring:message code="pass.types.uses" var="txtUses" htmlEscape="true"/>
    <spring:message code="pass.types.basePrice" var="txtBasePrice" htmlEscape="true"/>
    <spring:message code="pass.type.delete" var="txtDelete" htmlEscape="true"/>

    <div id="pass-type-texts" hidden
         data-delete-confirm="<spring:message code='pass.type.delete.confirm' htmlEscape='true'/>"
         data-empty-msg="<spring:message code='pass.types.empty' htmlEscape='true'/>"
         data-invalid-uses="<spring:message code='error.pass.invalidUses' htmlEscape='true'/>"
         data-invalid-price="<spring:message code='pass.types.invalidPrice' htmlEscape='true'/>"
         data-error-msg="<spring:message code='error.unexpected' htmlEscape='true'/>"></div>

    <p class="form-card__help"><spring:message code="pass.types.help"/></p>

    <%-- El formulario de alta va fuera de la tabla y sus campos se asocian con el atributo form --%>
    <form id="pass-type-new" method="post" action="<c:url value='/pass-types'/>"></form>

    <div class="table-card">
        <table class="data-table pass-types-table">
            <thead>
                <tr>
                    <th>${txtUses}</th>
                    <th>${txtBasePrice}</th>
                    <th class="col-actions"></th>
                </tr>
            </thead>
            <tbody>
                <c:if test="${empty passTypes}">
                    <tr>
                        <td colspan="3" class="muted"><spring:message code="pass.types.empty"/></td>
                    </tr>
                </c:if>
                <c:forEach var="tipo" items="${passTypes}">
                    <tr data-pass-type data-url="<c:url value='/api/pass-types/${tipo.id()}'/>">
                        <td>
                            <input type="text" name="uses" inputmode="numeric" autocomplete="off" required
                                   value="${tipo.uses()}" data-saved="${tipo.uses()}" aria-label="${txtUses}">
                        </td>
                        <td>
                            <input type="text" name="basePrice" inputmode="decimal" autocomplete="off" required
                                   value="${tipo.basePrice()}" data-saved="${tipo.basePrice()}" aria-label="${txtBasePrice}">
                        </td>
                        <td class="col-actions">
                            <button type="button" class="btn-icon" data-pass-type-delete aria-label="${txtDelete}" title="${txtDelete}">
                                <i class="fa-solid fa-trash" aria-hidden="true"></i>
                            </button>
                        </td>
                    </tr>
                </c:forEach>
            </tbody>
            <tfoot>
                <tr>
                    <td>
                        <input type="text" name="uses" form="pass-type-new" inputmode="numeric" autocomplete="off" required
                               pattern="[1-9][0-9]*" placeholder="${txtUses}" aria-label="${txtUses}">
                    </td>
                    <td>
                        <input type="text" name="basePrice" form="pass-type-new" inputmode="decimal" autocomplete="off" required
                               pattern="[0-9]+(\.[0-9]{1,2})?" placeholder="${txtBasePrice}" aria-label="${txtBasePrice}">
                    </td>
                    <td class="col-actions">
                        <button type="submit" class="btn btn-sm btn-primary" form="pass-type-new">
                            <i class="fa-solid fa-plus" aria-hidden="true"></i>
                            <spring:message code="pass.type.add"/>
                        </button>
                    </td>
                </tr>
            </tfoot>
        </table>
    </div>

    <t:modal id="confirm-modal" titleKey="modal.confirm.title">
        <jsp:attribute name="actions">
            <button type="submit" class="btn" value="cancel" autofocus><spring:message code="common.cancel"/></button>
            <button type="submit" class="btn btn-danger" value="accept"><spring:message code="common.confirm"/></button>
        </jsp:attribute>
        <jsp:body>
            <p data-modal-message></p>
        </jsp:body>
    </t:modal>

    <script src="<c:url value='/resources/scripts/modal.js'/>"></script>
    <script src="<c:url value='/resources/scripts/passes/types.js'/>"></script>
</t:layout>
