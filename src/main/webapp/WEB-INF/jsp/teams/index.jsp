<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>

<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<t:layout titleKey="team.list.titulo">
    <c:if test="${not empty mensajeOk}">
        <t:alert tipo="ok" mensaje="${mensajeOk}" toast="true"/>
    </c:if>

    <div class="actions actions--between">
        <h1><spring:message code="team.list.titulo"/></h1>
        <div class="display-flex align-center justify-center">
            <a class="btn btn-primary" href="<c:url value='/teams/new'/>"><spring:message code="team.new"/></a>
        </div>
    </div>

    <c:choose>
        <c:when test="${empty teams}">
            <p class="muted"><spring:message code="team.list.empty"/></p>
        </c:when>
        <c:otherwise>
            <table>
                <thead>
                    <tr>
                        <th><spring:message code="team.name"/></th>
                        <th><spring:message code="team.members"/></th>
                        <th><spring:message code="team.facilities"/></th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="team" items="${teams}">
                        <tr>
                            <td><c:out value="${team.name()}"/></td>
                            <td>
                                <ul class="plain-list">
                                    <c:forEach var="m" items="${team.members()}">
                                        <li><c:out value="${m.name()} ${m.surname()}"/></li>
                                    </c:forEach>
                                </ul>
                            </td>
                            <td>
                                <ul class="plain-list">
                                    <c:forEach var="f" items="${team.facilities()}">
                                        <li><c:out value="${f.name()}"/></li>
                                    </c:forEach>
                                </ul>
                            </td>
                        </tr>
                    </c:forEach>
                </tbody>
            </table>
        </c:otherwise>
    </c:choose>
</t:layout>
