<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>

<%--
    Texto de los términos y condiciones del registro de socios: una introducción y 16 apartados, cada uno con un
    título y hasta tres párrafos (account.terms.sN.title, account.terms.sN.p1..p3). Cada párrafo es opcional.

    Modelo esperado:
      invoiceRetentionYears   int   años que se conservan el nombre y NIF de los recibos tras la baja (argumento {0})
--%>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>

<div class="terms-content">
    <p class="terms-content__intro"><spring:message code="account.terms.updated"/></p>
    <c:forEach var="n" begin="1" end="16">
        <section class="terms-content__section">
            <h3><spring:message code="account.terms.s${n}.title"/></h3>
            <c:forEach var="p" begin="1" end="3">
                <spring:message code="account.terms.s${n}.p${p}" arguments="${invoiceRetentionYears}" var="paragraph" text=""/>
                <c:if test="${not empty paragraph}">
                    <p><c:out value="${paragraph}"/></p>
                </c:if>
            </c:forEach>
        </section>
    </c:forEach>
</div>
