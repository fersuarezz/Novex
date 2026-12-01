package giis.ips.domain.model.audit.summary;

import java.math.BigDecimal;
import java.time.YearMonth;

/** Ingresos de un mes: bonos vendidos, cuotas cobradas y alquileres. */
public record MonthlyRevenueDto(YearMonth month, BigDecimal passes, BigDecimal fees, BigDecimal rentals) {

    public BigDecimal total() {
        return passes.add(fees).add(rentals);
    }

    /** Para mostrar el mes con un formato de fecha (JSP no formatea {@link YearMonth}). */
    public java.time.LocalDate firstDay() {
        return month.atDay(1);
    }
}
