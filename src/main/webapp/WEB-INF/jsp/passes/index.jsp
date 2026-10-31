<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<%--
    Bonos del cliente.

    Modelo esperado:
      passes                List<PassDto>          bonos del cliente, del más reciente al más antiguo
      facilityTypes         List<FacilityTypeDto>  tipos de instalación que se usan con bono
      selectedFacilityType  String                 tipo por el que se filtra, o vacío para verlos todos
--%>
<t:layout titleKey="pass.list.title">
    <div class="page-header">
        <h1><spring:message code="pass.list.title"/></h1>
        <div class="actions">
            <c:if test="${currentRoles.contains('ADMIN')}">
                <a class="btn" href="<c:url value='/pass-types'/>">
                    <i class="fa-solid fa-sliders" aria-hidden="true"></i>
                    <spring:message code="nav.passTypes"/>
                </a>
            </c:if>
            <a class="btn btn-primary" href="<c:url value='/passes/new'/>">
                <i class="fa-solid fa-plus" aria-hidden="true"></i>
                <spring:message code="pass.new"/>
            </a>
        </div>
    </div>

    <div class="toolbar">
        <nav class="tabs" aria-label="<spring:message code='pass.list.filter'/>">
            <a class="tab ${empty selectedFacilityType ? 'tab-active' : ''}"
               ${empty selectedFacilityType ? 'aria-current="page"' : ''}
               href="<c:url value='/passes'/>">
                <spring:message code="facility.list.filter.all"/></a>
            <c:forEach var="tipo" items="${facilityTypes}">
                <a class="tab ${selectedFacilityType == tipo.name() ? 'tab-active' : ''}"
                   ${selectedFacilityType == tipo.name() ? 'aria-current="page"' : ''}
                   href="<c:url value='/passes'><c:param name='facilityType' value='${tipo.name()}'/></c:url>">
                    <spring:message code="facility.list.filter.${tipo.name()}" text="${tipo.name()}"/></a>
            </c:forEach>
        </nav>
    </div>

    <div class="table-card">
        <c:choose>
            <c:when test="${empty passes}">
                <p class="empty-state"><spring:message code="pass.list.empty"/></p>
            </c:when>
            <c:otherwise>
                <table class="data-table">
                    <thead>
                        <tr>
                            <th><spring:message code="pass.facilityType"/></th>
                            <th><spring:message code="pass.remainingUses"/></th>
                            <th><spring:message code="pass.boughtAt"/></th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:forEach var="pass" items="${passes}">
                            <tr>
                                <td>
                                    <span class="chip chip--primary">
                                        <spring:message code="facility.${pass.facilityType()}" text="${pass.facilityType()}"/>
                                    </span>
                                </td>
                                <td>
                                    <c:choose>
                                        <c:when test="${pass.remainingUses() == 0}">
                                            <span class="muted"><spring:message code="pass.usedUp"/></span>
                                        </c:when>
                                        <c:otherwise>
                                            <spring:message code="pass.uses" arguments="${pass.remainingUses()}"/>
                                        </c:otherwise>
                                    </c:choose>
                                </td>
                                <td><t:date-label value="${pass.boughtAt()}"/></td>
                            </tr>
                        </c:forEach>
                    </tbody>
                </table>
            </c:otherwise>
        </c:choose>
    </div>
</t:layout>
