package giis.ips.domain.model.dashboard;

import java.math.BigDecimal;

/**
 * Bonos gastados en una instalación en un periodo. Cada reserva activa gasta un uso de un bono.
 *
 * @param uses    usos gastados (reservas activas)
 * @param passes  bonos distintos de los que salen esos usos
 * @param revenue lo que valen esos usos: cada uso vale lo que se pagó por su bono dividido entre sus usos
 */
public record PassUsageDto(long uses, long passes, BigDecimal revenue) {
}
