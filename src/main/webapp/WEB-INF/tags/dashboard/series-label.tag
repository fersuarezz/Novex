<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="series" required="true" type="giis.ips.domain.model.dashboard.ComparedSeriesDto" %>
<%@ attribute name="byPeriod" required="false" type="java.lang.Boolean" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="d" tagdir="/WEB-INF/tags/dashboard" %>
<%-- Nombre de un elemento comparado: sus fechas si lo que se compara son periodos; si no, lo que abarca su filtro --%>
<c:choose>
    <c:when test="${byPeriod}"><t:date-range start="${series.range().from()}" end="${series.range().to()}"/></c:when>
    <c:otherwise><d:scope-label filter="${series.filter()}"/></c:otherwise>
</c:choose>
