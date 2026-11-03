package giis.ips.service.dashboard;

import giis.ips.domain.model.dashboard.CourseEnrolmentDto;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;

import java.math.BigDecimal;
import java.util.List;

public interface CourseStatsDao {

    /** Importe de los recibos de cursos con fecha de valor en el rango, sin contar los devueltos por el banco. */
    BigDecimal invoicedRevenue(DateRange range, DashboardFilter filter);

    /** Inscripciones (activas o en espera) hechas dentro del rango que no se han cancelado. */
    long newEnrolments(DateRange range, DashboardFilter filter);

    /** Cursos que se imparten algún día del rango con sus inscripciones actuales, por fecha de inicio. */
    List<CourseEnrolmentDto> enrolmentsByCourse(DateRange range, DashboardFilter filter);
}
