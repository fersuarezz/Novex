<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="rows" required="true" type="java.util.List" %>
<%@ attribute name="titleKey" required="true" %>
<%@ attribute name="groupKey" required="true" description="Texto de la primera columna" %>
<%@ attribute name="kind" required="true" description="type, facility o employee" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="a" tagdir="/WEB-INF/tags/audit" %>
<%-- Incidencias de un desglose (por tipo, instalación o empleado). Por empleado no hay "abiertas": las abre quien las
     reporta, no el asignado --%>
<section class="audit-table-block">
    <h3 class="audit-table-block__title"><spring:message code="${titleKey}"/></h3>
    <c:choose>
        <c:when test="${empty rows}">
            <p class="empty-state"><spring:message code="audit.summary.empty"/></p>
        </c:when>
        <c:otherwise>
            <div class="table-scroll">
                <table class="data-table audit-summary-table">
                    <thead>
                        <tr>
                            <th scope="col"><spring:message code="${groupKey}"/></th>
                            <c:if test="${kind != 'employee'}">
                                <th scope="col" class="col-number"><spring:message code="audit.summary.tickets.opened"/></th>
                            </c:if>
                            <th scope="col" class="col-number"><spring:message code="audit.summary.tickets.closed"/></th>
                            <th scope="col" class="col-number"><spring:message code="audit.summary.tickets.pending"/></th>
                            <%-- En la cabecera, la forma corta para que la tabla quepa en media columna; la larga, al pasar el ratón --%>
                            <th scope="col" class="col-number">
                                <abbr title="<spring:message code='audit.summary.tickets.average'/>"><spring:message code="audit.summary.tickets.averageShort"/></abbr>
                            </th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:forEach var="r" items="${rows}">
                            <tr>
                                <th scope="row">
                                    <c:choose>
                                        <c:when test="${kind == 'type'}"><spring:message code="ticket.type.${r.name()}"/></c:when>
                                        <c:otherwise><c:out value="${r.name()}"/></c:otherwise>
                                    </c:choose>
                                </th>
                                <c:if test="${kind != 'employee'}"><td class="col-number">${r.opened()}</td></c:if>
                                <td class="col-number">${r.closed()}</td>
                                <td class="col-number">${r.pending()}</td>
                                <td class="col-number"><a:hours value="${r.averageHours()}"/></td>
                            </tr>
                        </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</section>
