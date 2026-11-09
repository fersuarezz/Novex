package giis.ips.service.dashboard;

import giis.ips.domain.model.dashboard.CourseEnrolmentDto;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface CourseStatsDao {

    /**
     * Importe de las cuotas de cursos con fecha de valor en el rango cuyo recibo está cobrado: por petición del PO,
     * los recibos sin exportar, pendientes de respuesta o devueltos por el banco no cuentan.
     */
    default BigDecimal collectedRevenue(DateRange range, DashboardFilter filter) {
        return collectedRevenueByDay(range, filter).values().stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    /** Lo mismo que {@link #collectedRevenue}, por fecha de valor. Solo aparecen los días con cuotas cobradas. */
    Map<LocalDate, BigDecimal> collectedRevenueByDay(DateRange range, DashboardFilter filter);

    /** Inscripciones (activas o en espera) hechas dentro del rango que no se han cancelado. */
    long newEnrolments(DateRange range, DashboardFilter filter);

    /** Cursos que se imparten algún día del rango con sus inscripciones actuales, por fecha de inicio. */
    List<CourseEnrolmentDto> enrolmentsByCourse(DateRange range, DashboardFilter filter);
}
