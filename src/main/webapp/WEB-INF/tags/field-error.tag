<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="code" required="true" description="Clave del mensaje de error" %>
<%@ attribute name="denied" required="false" type="java.lang.Boolean"
              description="true si la solicitud se ha guardado como denegada" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%-- Mensaje de error debajo del campo que lo provoca --%>
<p class="field-error" role="alert">
    <i class="fa-solid fa-circle-exclamation" aria-hidden="true"></i>
    <span>
        <spring:message code="${code}"/>
        <c:if test="${denied}">
            <small class="field-error__note"><spring:message code="absencerequest.deniedNote"/></small>
        </c:if>
    </span>
</p>
