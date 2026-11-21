<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<%--
    Recibos para el administrador: búsqueda por mes y cliente, generación de recibos y exportación en lotes.

    Modelo esperado:
      receipts            List<ReceiptDto>                 recibos guardados que cumplen el filtro
      notGeneratedReceipts List<NotGeneratedReceiptDto>    recibos calculados, sin guardar, que cumplen el filtro
      notGeneratedByClient Map<Long, NotGeneratedReceiptDto> recibo calculado de cada cliente con cuotas sin cobrar
      month               YearMonth                        mes de emisión filtrado (puede ser null)
      clientId            Long                             cliente filtrado (puede ser null)
      clients             List<UserDto>                    todos los clientes, para el filtro
      activeClients       List<UserDto>                    clientes a los que se puede generar recibo
      clientNames         Map<Long, String>                nombre y apellidos de cada cliente
      bankCodes           Map<Long, String>                entidad bancaria de cada cliente
      pendingByBank       Map<String, List<ReceiptDto>>    recibos generados sin lote, por entidad, para exportar
      returnedReceipts    List<ReceiptDto>                 recibos devueltos de todas las entidades, para reclamarlos
      pendingReissues     List<NotGeneratedReceiptDto>     reemisiones sin generar de los recibos reclamados; se
                                                           generan y se envían al exportar un lote
      batches             List<ReceiptBatchDto>            lotes exportados, del más reciente al más antiguo
      responseFormats     Set<String>                      extensiones de los ficheros de respuesta del banco
      returnSurchargePercent String                        recargo al reclamar un recibo devuelto, en %

    Generar recibos, reclamar los devueltos (Recibos incorrientes), exportar lotes (con las reemisiones de los
    reclamados, si se pide) y cargar la respuesta del banco se piden a la API desde receipts/receipts.js.
--%>
<t:layout titleKey="receipt.list.title" wide="true">
    <spring:message code="receipt.details" var="txtDetails"/>

    <div class="page-header">
        <h1><spring:message code="receipt.list.title"/></h1>
        <div class="actions">
            <button type="button" class="btn" data-modal-open="returned-modal">
                <i class="fa-solid fa-rotate-left" aria-hidden="true"></i>
                <spring:message code="receipt.returned.title"/>
            </button>
            <button type="button" class="btn" data-modal-open="generate-modal">
                <i class="fa-solid fa-file-invoice" aria-hidden="true"></i>
                <spring:message code="receipt.generate"/>
            </button>
            <button type="button" class="btn" data-modal-open="response-modal">
                <i class="fa-solid fa-file-import" aria-hidden="true"></i>
                <spring:message code="receipt.response.new"/>
            </button>
            <button type="button" class="btn btn-primary" data-modal-open="batch-modal">
                <i class="fa-solid fa-layer-group" aria-hidden="true"></i>
                <spring:message code="receipt.batch.new"/>
            </button>
        </div>
    </div>

    <div class="toolbar">
        <form method="get" class="filter">
            <label class="filter-field"><spring:message code="receipt.filter.month"/>
                <input type="month" name="month" value="${month}"></label>
            <label class="filter-field"><spring:message code="receipt.filter.client"/>
                <select name="clientId">
                    <option value=""><spring:message code="receipt.filter.allClients"/></option>
                    <c:forEach var="client" items="${clients}">
                        <option value="${client.id()}" ${client.id() == clientId ? 'selected' : ''}>
                            <c:out value="${client.name()} ${client.surname()}"/>
                        </option>
                    </c:forEach>
                </select></label>
            <button type="submit" class="btn btn-primary"><spring:message code="receipt.filter.search"/></button>
        </form>
    </div>

    <div class="table-card">
        <c:choose>
            <c:when test="${empty month and empty clientId}">
                <p class="empty-state"><spring:message code="receipt.filter.noCriteria"/></p>
            </c:when>
            <c:when test="${empty receipts and empty notGeneratedReceipts}">
                <p class="empty-state"><spring:message code="receipt.list.empty"/></p>
            </c:when>
            <c:otherwise>
                <table class="data-table">
                    <thead>
                        <tr>
                            <th><spring:message code="receipt.id"/></th>
                            <th><spring:message code="receipt.client"/></th>
                            <th><spring:message code="receipt.issueDate"/></th>
                            <th><spring:message code="receipt.valueDate"/></th>
                            <th class="col-number"><spring:message code="receipt.total"/></th>
                            <th><spring:message code="receipt.status"/></th>
                            <th class="col-actions"></th>
                        </tr>
                    </thead>
                    <tbody>
                        <%-- Calculados, sin guardar: todavía no tienen número --%>
                        <c:forEach var="receipt" items="${notGeneratedReceipts}">
                            <%-- Un cliente puede tener a la vez sus cuotas sin cobrar y reemisiones sin generar --%>
                            <c:choose>
                                <c:when test="${empty receipt.reissueOfId()}"><c:set var="rowId" value="not-generated-${receipt.clientId()}"/></c:when>
                                <c:otherwise><c:set var="rowId" value="reissue-${receipt.reissueOfId()}"/></c:otherwise>
                            </c:choose>
                            <tr>
                                <td class="nowrap">
                                    <span class="cell-primary">&mdash;</span>
                                    <span class="cell-secondary"><spring:message code="receipt.lines.count"
                                            arguments="${receipt.lines().size()}"/></span>
                                </td>
                                <td>
                                    <span class="cell-primary"><c:out value="${clientNames[receipt.clientId()]}" default="#${receipt.clientId()}"/></span>
                                    <span class="cell-secondary"><spring:message code="receipt.bank.value"
                                            arguments="${bankCodes[receipt.clientId()]}"/></span>
                                </td>
                                <td class="nowrap"><t:date-label value="${receipt.issueDate()}"/></td>
                                <td class="nowrap"><t:date-label value="${receipt.valueDate()}"/></td>
                                <td class="col-number nowrap"><t:money value="${receipt.total()}"/></td>
                                <td>
                                    <span class="badge badge-${receipt.status()}"><spring:message code="receipt.status.${receipt.status()}"/></span>
                                    <t:claim-label claim="${receipt.claim()}" reissueOf="${receipt.reissueOfId()}"/>
                                </td>
                                <td class="col-actions">
                                    <button type="button" class="btn-icon" data-toggle-row
                                            aria-expanded="false" aria-controls="${rowId}"
                                            aria-label="${txtDetails}" title="${txtDetails}">
                                        <i class="fa-solid fa-chevron-down" aria-hidden="true"></i>
                                    </button>
                                </td>
                            </tr>
                            <tr id="${rowId}" class="detail-row" hidden>
                                <td colspan="7">
                                    <div class="detail-panel">
                                        <table class="data-table">
                                            <thead>
                                                <tr>
                                                    <th><spring:message code="receipt.line.concept"/></th>
                                                    <th class="col-number"><spring:message code="receipt.line.amount"/></th>
                                                </tr>
                                            </thead>
                                            <tbody>
                                                <c:forEach var="line" items="${receipt.lines()}">
                                                    <tr>
                                                        <td><c:out value="${line.concept()}"/></td>
                                                        <td class="col-number nowrap"><t:money value="${line.amount()}"/></td>
                                                    </tr>
                                                </c:forEach>
                                                <c:if test="${not empty receipt.surcharge()}">
                                                    <tr>
                                                        <td><spring:message code="receipt.line.surcharge"/></td>
                                                        <td class="col-number nowrap"><t:money value="${receipt.surcharge()}"/></td>
                                                    </tr>
                                                </c:if>
                                            </tbody>
                                        </table>
                                    </div>
                                </td>
                            </tr>
                        </c:forEach>
                        <c:forEach var="receipt" items="${receipts}">
                            <tr>
                                <td class="nowrap">
                                    <span class="cell-primary">#${receipt.id()}</span>
                                    <span class="cell-secondary"><spring:message code="receipt.lines.count"
                                            arguments="${receipt.lines().size()}"/></span>
                                </td>
                                <td>
                                    <span class="cell-primary"><c:out value="${clientNames[receipt.clientId()]}" default="#${receipt.clientId()}"/></span>
                                    <span class="cell-secondary"><spring:message code="receipt.bank.value"
                                            arguments="${bankCodes[receipt.clientId()]}"/></span>
                                </td>
                                <td class="nowrap"><t:date-label value="${receipt.issueDate()}"/></td>
                                <td class="nowrap"><t:date-label value="${receipt.valueDate()}"/></td>
                                <td class="col-number nowrap"><t:money value="${receipt.total()}"/></td>
                                <td>
                                    <span class="badge badge-${receipt.status()}"><spring:message code="receipt.status.${receipt.status()}"/></span>
                                    <c:if test="${not empty receipt.batchId()}">
                                        <span class="cell-secondary"><spring:message code="receipt.batchLabel"
                                                arguments="${receipt.batchId()}"/></span>
                                    </c:if>
                                    <c:if test="${not empty receipt.returnReason()}">
                                        <span class="cell-secondary"><c:out value="${receipt.returnReason()}"/></span>
                                    </c:if>
                                    <t:claim-label claim="${receipt.claim()}" reissueOf="${receipt.reissueOfId()}"/>
                                </td>
                                <td class="col-actions">
                                    <button type="button" class="btn-icon" data-toggle-row
                                            aria-expanded="false" aria-controls="lines-${receipt.id()}"
                                            aria-label="${txtDetails}" title="${txtDetails}">
                                        <i class="fa-solid fa-chevron-down" aria-hidden="true"></i>
                                    </button>
                                </td>
                            </tr>
                            <tr id="lines-${receipt.id()}" class="detail-row" hidden>
                                <td colspan="7">
                                    <div class="detail-panel">
                                        <table class="data-table">
                                            <thead>
                                                <tr>
                                                    <th><spring:message code="receipt.line.concept"/></th>
                                                    <th class="col-number"><spring:message code="receipt.line.amount"/></th>
                                                </tr>
                                            </thead>
                                            <tbody>
                                                <c:forEach var="line" items="${receipt.lines()}">
                                                    <tr>
                                                        <td><c:out value="${line.concept()}"/></td>
                                                        <td class="col-number nowrap"><t:money value="${line.amount()}"/></td>
                                                    </tr>
                                                </c:forEach>
                                                <c:if test="${not empty receipt.surcharge()}">
                                                    <tr>
                                                        <td><spring:message code="receipt.line.surcharge"/></td>
                                                        <td class="col-number nowrap"><t:money value="${receipt.surcharge()}"/></td>
                                                    </tr>
                                                </c:if>
                                            </tbody>
                                        </table>
                                    </div>
                                </td>
                            </tr>
                        </c:forEach>
                    </tbody>
                </table>
            </c:otherwise>
        </c:choose>
    </div>

    <h2 class="section-title"><spring:message code="receipt.batches.title"/></h2>
    <div class="table-card">
        <c:choose>
            <c:when test="${empty batches}">
                <p class="empty-state"><spring:message code="receipt.batches.empty"/></p>
            </c:when>
            <c:otherwise>
                <table class="data-table">
                    <thead>
                        <tr>
                            <th><spring:message code="receipt.batch.id"/></th>
                            <th><spring:message code="receipt.bank"/></th>
                            <th class="col-number"><spring:message code="receipt.batch.receipts"/></th>
                            <th class="col-number"><spring:message code="receipt.total"/></th>
                            <th><spring:message code="receipt.batch.exportedAt"/></th>
                            <th><spring:message code="receipt.batch.response"/></th>
                        </tr>
                    </thead>
                    <tbody>
                        <spring:message code="receipt.batch.response.download" var="txtDownloadResponse" htmlEscape="true"/>
                        <c:forEach var="batchDto" items="${batches}">
                            <c:set var="batch" value="${batchDto.batch()}"/>
                            <c:set var="intake" value="${batchDto.intake()}"/>
                            <tr>
                                <td class="nowrap"><span class="cell-primary">#${batch.id()}</span></td>
                                <td class="nowrap"><c:out value="${batch.bankCode()}"/></td>
                                <td class="col-number">${batchDto.receipts().size()}</td>
                                <td class="col-number nowrap"><t:money value="${batchDto.total()}"/></td>
                                <td class="nowrap"><t:date-label value="${batch.createdAt()}"/></td>
                                <td>
                                    <c:choose>
                                        <c:when test="${empty intake}">
                                            <span class="badge badge-ISSUED"><spring:message code="receipt.batch.response.pending"/></span>
                                        </c:when>
                                        <c:otherwise>
                                            <span class="cell-primary nowrap"><t:date-label value="${intake.date()}"/></span>
                                            <a class="cell-secondary" download
                                               href="<c:url value='/api/receipts/batches/${batch.id()}/response'/>"
                                               title="${txtDownloadResponse}">
                                                <i class="fa-solid fa-file-arrow-down" aria-hidden="true"></i>
                                                <c:out value="${intake.fileName()}"/>
                                            </a>
                                        </c:otherwise>
                                    </c:choose>
                                </td>
                            </tr>
                        </c:forEach>
                    </tbody>
                </table>
            </c:otherwise>
        </c:choose>
    </div>

    <%-- receipts.js sustituye {0} por el número de recibos marcados --%>
    <spring:message code="receipt.reclaim.confirm.bulk" htmlEscape="true"
            arguments="{0},${returnSurchargePercent}" var="txtReclaimBulkConfirm"/>
    <%-- Textos y direcciones para receipts.js --%>
    <div id="receipt-texts" hidden
         data-generate-url="<c:url value='/api/receipts'/>"
         data-receipts-url="<c:url value='/api/receipts/'/>"
         data-batch-url="<c:url value='/api/receipts/batches'/>"
         data-response-url="<c:url value='/api/receipts/batches/response'/>"
         data-selected-one-msg="<spring:message code='receipt.batch.new.selected.one' htmlEscape='true'/>"
         data-selected-many-msg="<spring:message code='receipt.batch.new.selected.many' htmlEscape='true'/>"
         data-exported-one-msg="<spring:message code='receipt.batchExported.one' htmlEscape='true'/>"
         data-exported-many-msg="<spring:message code='receipt.batchExported.many' htmlEscape='true'/>"
         data-reclaim-confirm-msg="${txtReclaimBulkConfirm}"
         data-error-msg="<spring:message code='error.unexpected' htmlEscape='true'/>"></div>

    <%-- Recibos incorrientes: todos los devueltos del sistema, de cualquier entidad, marcados para reclamarlos. Al
         reclamarlos su reemisión queda sin generar hasta que se genera en Generar recibos. Los mensajes se muestran
         en la fila porque los avisos emergentes quedarían detrás del diálogo. --%>
    <t:modal id="returned-modal" titleKey="receipt.returned.title" styleClass="modal--wide">
        <jsp:attribute name="actions">
            <button type="button" class="btn" data-modal-close><spring:message code="common.close"/></button>
        </jsp:attribute>
        <jsp:body>
            <c:choose>
                <c:when test="${empty returnedReceipts}">
                    <p class="empty-state"><spring:message code="receipt.returned.empty"/></p>
                </c:when>
                <c:otherwise>
                    <p class="muted"><spring:message code="receipt.returned.help"
                            arguments="${returnSurchargePercent}"/></p>
                    <div class="modal-section__toolbar" data-returned-toolbar>
                        <label class="check-all">
                            <input type="checkbox" data-select-all checked>
                            <spring:message code="receipt.generate.selectAll"/>
                        </label>
                        <button type="button" class="btn btn-primary btn-sm" data-bulk>
                            <spring:message code="receipt.reclaim.bulk"/>
                        </button>
                    </div>
                    <table class="data-table">
                        <thead>
                            <tr>
                                <th class="col-check"></th>
                                <th><spring:message code="receipt.id"/></th>
                                <th><spring:message code="receipt.client"/></th>
                                <th><spring:message code="receipt.returned.reason"/></th>
                                <th class="col-number"><spring:message code="receipt.total"/></th>
                                <th></th>
                            </tr>
                        </thead>
                        <tbody>
                            <c:forEach var="returned" items="${returnedReceipts}">
                                <tr>
                                    <td class="col-check">
                                        <input type="checkbox" data-select checked aria-label="#${returned.id()}"
                                               value="${returned.id()}">
                                    </td>
                                    <td class="nowrap">
                                        <span class="cell-primary">#${returned.id()}</span>
                                        <t:claim-label claim="${returned.claim()}" reissueOf="${returned.reissueOfId()}"/>
                                    </td>
                                    <td>
                                        <span class="cell-primary"><c:out value="${clientNames[returned.clientId()]}" default="#${returned.clientId()}"/></span>
                                        <span class="cell-secondary"><spring:message code="receipt.bank.value"
                                                arguments="${bankCodes[returned.clientId()]}"/></span>
                                    </td>
                                    <td><c:out value="${returned.returnReason()}"/></td>
                                    <td class="col-number nowrap"><t:money value="${returned.total()}"/></td>
                                    <td>
                                        <span class="cell-secondary" data-generate-msg></span>
                                        <span class="badge badge-RECLAIMED" data-generated hidden>
                                            <i class="fa-solid fa-check" aria-hidden="true"></i>
                                            <spring:message code="receipt.status.RECLAIMED"/>
                                        </span>
                                    </td>
                                </tr>
                            </c:forEach>
                        </tbody>
                    </table>
                </c:otherwise>
            </c:choose>
        </jsp:body>
    </t:modal>

    <t:modal id="generate-modal" titleKey="receipt.generate.title" styleClass="modal--wide">
        <jsp:attribute name="actions">
            <button type="button" class="btn" data-modal-close><spring:message code="common.close"/></button>
        </jsp:attribute>
        <jsp:body>
            <%-- Se marcan las filas, o todas, y se genera lo marcado; cada fila tiene también su botón. Los mensajes
                 se muestran en la fila porque los avisos emergentes quedarían detrás del diálogo.
                 Las reemisiones de los recibos reclamados no se generan aquí, sino al exportar un lote. --%>
            <details class="modal-section" open>
                <summary>
                    <span class="modal-section__title"><spring:message code="receipt.generate.pending.title"/></span>
                    <span class="modal-section__count">${notGeneratedByClient.size()}</span>
                </summary>
                <p class="muted"><spring:message code="receipt.generate.help"/></p>
                <c:choose>
                    <c:when test="${empty activeClients}">
                        <p class="empty-state"><spring:message code="receipt.generate.noClients"/></p>
                    </c:when>
                    <c:otherwise>
                        <div class="modal-section__toolbar" data-bulk-group>
                            <label class="check-all">
                                <input type="checkbox" data-select-all>
                                <spring:message code="receipt.generate.selectAll"/>
                            </label>
                            <button type="button" class="btn btn-primary btn-sm" data-bulk disabled>
                                <spring:message code="receipt.generate.bulk"/>
                            </button>
                        </div>
                        <table class="data-table" data-bulk-rows>
                            <tbody>
                                <c:forEach var="client" items="${activeClients}">
                                    <c:set var="calculated" value="${notGeneratedByClient[client.id()]}"/>
                                    <tr>
                                        <td class="col-check">
                                            <c:if test="${not empty calculated}">
                                                <input type="checkbox" data-select
                                                       aria-label="<c:out value='${client.name()} ${client.surname()}'/>">
                                            </c:if>
                                        </td>
                                        <td>
                                            <span class="cell-primary"><c:out value="${client.name()} ${client.surname()}"/></span>
                                            <%-- Lo que se generaría y, después, el resultado --%>
                                            <span class="cell-secondary" data-generate-msg>
                                                <c:choose>
                                                    <c:when test="${empty calculated}"><spring:message code="receipt.generate.nothingPending"/></c:when>
                                                    <c:otherwise>
                                                        <spring:message code="receipt.lines.count" arguments="${calculated.lines().size()}"/>
                                                        &middot; <t:money value="${calculated.total()}"/>
                                                    </c:otherwise>
                                                </c:choose>
                                            </span>
                                        </td>
                                        <td class="col-actions">
                                            <c:if test="${not empty calculated}">
                                                <button type="button" class="btn btn-sm" data-generate="${client.id()}">
                                                    <spring:message code="receipt.generate.button"/>
                                                </button>
                                            </c:if>
                                            <span class="badge badge-COLLECTED" data-generated hidden>
                                                <i class="fa-solid fa-check" aria-hidden="true"></i>
                                                <spring:message code="receipt.generate.done"/>
                                            </span>
                                        </td>
                                    </tr>
                                </c:forEach>
                            </tbody>
                        </table>
                    </c:otherwise>
                </c:choose>
            </details>
        </jsp:body>
    </t:modal>

    <t:modal id="batch-modal" titleKey="receipt.batch.new.title" styleClass="modal--wide">
        <jsp:attribute name="actions">
            <span class="card-counter" data-batch-counter></span>
            <button type="button" class="btn" data-modal-close><spring:message code="common.cancel"/></button>
            <c:if test="${not empty pendingByBank or not empty pendingReissues}">
                <button type="button" class="btn btn-primary" data-create-batch disabled
                        title="<spring:message code='receipt.batch.new.atLeastOne' htmlEscape='true'/>">
                    <spring:message code="receipt.batch.new.button"/>
                </button>
            </c:if>
        </jsp:attribute>
        <jsp:body>
            <c:if test="${not empty pendingReissues}">
                <%-- Se genera la reemisión de cada recibo reclamado y va en el lote, de cualquier entidad --%>
                <label class="check-all">
                    <input type="checkbox" data-include-reclaimed data-count="${pendingReissues.size()}">
                    <spring:message code="receipt.batch.new.reclaimed" arguments="${pendingReissues.size()}"/>
                </label>
                <p class="muted"><spring:message code="receipt.batch.new.reclaimed.help"
                        arguments="${returnSurchargePercent}"/></p>
            </c:if>
            <p class="field-error" role="alert" data-batch-error hidden></p>
            <c:choose>
                <c:when test="${empty pendingByBank}">
                    <c:if test="${empty pendingReissues}">
                        <p class="empty-state"><spring:message code="receipt.batch.new.empty"/></p>
                    </c:if>
                </c:when>
                <c:otherwise>
                    <p class="muted"><spring:message code="receipt.batch.new.help"/></p>
                    <table class="data-table">
                        <thead>
                            <tr>
                                <th></th>
                                <th><spring:message code="receipt.id"/></th>
                                <th><spring:message code="receipt.client"/></th>
                                <th><spring:message code="receipt.issueDate"/></th>
                                <th class="col-number"><spring:message code="receipt.total"/></th>
                            </tr>
                        </thead>
                        <c:forEach var="group" items="${pendingByBank}">
                            <tbody>
                                <tr class="group-row">
                                    <td>
                                        <input type="checkbox" id="bank-${group.key}" data-select-bank="${group.key}"
                                               aria-label="<spring:message code='receipt.batch.new.selectBank' arguments='${group.key}' htmlEscape='true'/>"
                                               title="<spring:message code='receipt.batch.new.selectBank' arguments='${group.key}' htmlEscape='true'/>">
                                    </td>
                                    <td colspan="4">
                                        <label for="bank-${group.key}" class="cell-primary"><spring:message code="receipt.bank.value"
                                                arguments="${group.key}"/></label>
                                    </td>
                                </tr>
                                <c:forEach var="receipt" items="${group.value}">
                                    <tr>
                                        <td><input type="checkbox" id="batch-${receipt.id()}" value="${receipt.id()}"
                                                   data-batch-receipt data-bank="${group.key}"></td>
                                        <td class="nowrap"><label for="batch-${receipt.id()}">#${receipt.id()}</label></td>
                                        <td>
                                            <c:out value="${clientNames[receipt.clientId()]}" default="#${receipt.clientId()}"/>
                                            <t:claim-label claim="${receipt.claim()}" reissueOf="${receipt.reissueOfId()}"/>
                                        </td>
                                        <td class="nowrap"><t:date-label value="${receipt.issueDate()}"/></td>
                                        <td class="col-number nowrap"><t:money value="${receipt.total()}"/></td>
                                    </tr>
                                </c:forEach>
                            </tbody>
                        </c:forEach>
                    </table>
                </c:otherwise>
            </c:choose>
        </jsp:body>
    </t:modal>

    <t:modal id="response-modal" titleKey="receipt.response.new.title" styleClass="modal--wide">
        <jsp:attribute name="actions">
            <button type="button" class="btn" data-modal-close><spring:message code="common.cancel"/></button>
            <button type="button" class="btn btn-primary" data-load-response disabled
                    title="<spring:message code='receipt.response.selectFile' htmlEscape='true'/>">
                <spring:message code="receipt.response.button"/>
            </button>
        </jsp:attribute>
        <jsp:body>
            <c:set var="formatList" value=""/>
            <c:set var="acceptList" value=""/>
            <c:forEach var="format" items="${responseFormats}" varStatus="loop">
                <c:set var="formatList" value="${formatList}${loop.first ? '' : ', '}${format}"/>
                <c:set var="acceptList" value="${acceptList}${loop.first ? '' : ','}.${format}"/>
            </c:forEach>
            <p class="muted"><spring:message code="receipt.response.new.help"/></p>
            <p class="field-error" role="alert" data-response-error hidden></p>
            <%-- El campo nativo queda oculto: la zona entera lo abre al pulsarla y admite soltar el fichero --%>
            <label class="file-drop" data-response-drop>
                <input type="file" name="file" class="visually-hidden" accept="${acceptList}" data-response-file
                       required>
                <i class="fa-solid fa-file-arrow-up file-drop__icon" aria-hidden="true"></i>
                <span class="file-drop__title" data-response-file-name
                      data-empty="<spring:message code='receipt.response.drop' htmlEscape='true'/>"><spring:message
                        code="receipt.response.drop"/></span>
                <%-- La lista lleva comas: con el separador por defecto (la coma) solo llegaría el primer formato --%>
                <span class="file-drop__hint"><spring:message code="receipt.response.formats"
                        arguments="${formatList}" argumentSeparator="|"/></span>
            </label>
            <details>
                <summary><spring:message code="receipt.response.examples"/></summary>
<pre>JSON
{"batchId": 3, "rejected": [{"receiptId": 7, "reason": "Sin fondos"}]}

XML
&lt;bankResponse&gt;
    &lt;batchId&gt;3&lt;/batchId&gt;
    &lt;rejected&gt;
        &lt;receipt&gt;&lt;receiptId&gt;7&lt;/receiptId&gt;&lt;reason&gt;Sin fondos&lt;/reason&gt;&lt;/receipt&gt;
    &lt;/rejected&gt;
&lt;/bankResponse&gt;

CSV
batchId;receiptId;reason
3;7;Sin fondos</pre>
            </details>
        </jsp:body>
    </t:modal>

    <t:modal id="confirm-modal" titleKey="modal.confirm.title">
        <jsp:attribute name="actions">
            <button type="submit" class="btn" value="cancel" autofocus><spring:message code="common.cancel"/></button>
            <button type="submit" class="btn btn-primary" value="accept"><spring:message code="common.confirm"/></button>
        </jsp:attribute>
        <jsp:body>
            <p data-modal-message></p>
        </jsp:body>
    </t:modal>

    <script src="<c:url value='/resources/scripts/modal.js'/>"></script>
    <script src="<c:url value='/resources/scripts/expandable-rows.js'/>"></script>
    <script src="<c:url value='/resources/scripts/receipts/receipts.js'/>"></script>
</t:layout>
