<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="rows" required="true" type="java.util.List" %>
<%@ attribute name="titleKey" required="true" %>
<%@ attribute name="groupKey" required="true" description="Texto de la primera columna" %>
<%@ attribute name="withCancelled" required="true" type="java.lang.Boolean" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%-- Órdenes de reparación de un desglose (por instalación o por quien las abrió). Las reservas canceladas no se
     reparten por empleado --%>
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
                            <th scope="col" class="col-number"><spring:message code="audit.summary.repairs.opened"/></th>
                            <th scope="col" class="col-number"><spring:message code="audit.summary.repairs.hours"/></th>
                            <th scope="col" class="col-number"><spring:message code="audit.summary.repairs.finished"/></th>
                            <c:if test="${withCancelled}">
                                <th scope="col" class="col-number"><spring:message code="audit.summary.repairs.cancelled"/></th>
                            </c:if>
                        </tr>
                    </thead>
                    <tbody>
                        <c:forEach var="r" items="${rows}">
                            <tr>
                                <th scope="row"><c:out value="${r.name()}"/></th>
                                <td class="col-number">${r.opened()}</td>
                                <td class="col-number">${r.estimatedHours()}</td>
                                <td class="col-number">${r.finished()}</td>
                                <c:if test="${withCancelled}"><td class="col-number">${r.cancelledBookings()}</td></c:if>
                            </tr>
                        </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</section>
