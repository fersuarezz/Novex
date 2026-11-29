package giis.ips.domain.model.audit.summary;

import java.math.BigDecimal;
import java.util.List;

/**
 * Actividad económica del club en el rango. Como en el dashboard, los bonos cuentan el día de su compra y de las cuotas
 * de cursos solo se ingresa lo cobrado; el resto de estados se muestran aparte para ver lo pendiente y lo devuelto.
 *
 * @param passesRevenue lo pagado por bonos
 * @param passPurchases compras de bonos (una compra puede llevar varios bonos)
 * @param passesSold    bonos vendidos
 * @param fees          cuotas de cursos con fecha de valor en el rango, por estado de su recibo (todos los estados)
 * @param byMonth       ingresos de cada mes del rango, incluidos los que no tienen ninguno
 */
public record EconomicSummaryDto(
        BigDecimal passesRevenue,
        long passPurchases,
        long passesSold,
        List<FeeStatusDto> fees,
        List<MonthlyRevenueDto> byMonth
) {
    public EconomicSummaryDto {
        fees = List.copyOf(fees);
        byMonth = List.copyOf(byMonth);
    }

    /** Cuotas ya cobradas. */
    public BigDecimal collectedFees() {
        return fees.stream()
                .filter(FeeStatusDto::isIncome)
                .map(FeeStatusDto::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Ingresos: bonos más cuotas cobradas. */
    public BigDecimal totalRevenue() {
        return passesRevenue.add(collectedFees());
    }
}
