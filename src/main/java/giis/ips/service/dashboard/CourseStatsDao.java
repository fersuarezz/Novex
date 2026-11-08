package giis.ips.service.dashboard;

import giis.ips.domain.model.dashboard.CourseEnrolmentDto;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;

import java.math.BigDecimal;
import java.util.List;

public interface CourseStatsDao {

    /**
     * Importe de las cuotas de cursos con fecha de valor en el rango cuyo recibo está cobrado: por petición del PO,
     * los recibos sin exportar, pendientes de respuesta o devueltos por el banco no cuentan.
     */
    BigDecimal collectedRevenue(DateRange range, DashboardFilter filter);

    /** Inscripciones (activas o en espera) hechas dentro del rango que no se han cancelado. */
    long newEnrolments(DateRange range, DashboardFilter filter);

    /** Cursos que se imparten algún día del rango con sus inscripciones actuales, por fecha de inicio. */
    List<CourseEnrolmentDto> enrolmentsByCourse(DateRange range, DashboardFilter filter);
}
