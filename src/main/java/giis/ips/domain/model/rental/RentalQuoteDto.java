package giis.ips.domain.model.rental;

import java.math.BigDecimal;

/**
 * Lo que cuesta alquilar una instalación un día, antes de confirmarlo.
 *
 * @param price            precio del alquiler
 * @param affectedBookings reservas de socios que se cancelarán (a cada socio se le devuelve el uso del bono y se le
 *                         compensa con usos extra)
 * @param usePrice         precio de uso individual que paga la empresa por cada reserva cancelada
 * @param usesCharge       lo que paga la empresa por todas las reservas canceladas
 * @param deposit          fianza
 */
public record RentalQuoteDto(
        BigDecimal price,
        int affectedBookings,
        BigDecimal usePrice,
        BigDecimal usesCharge,
        BigDecimal deposit
) {
    /** Precio del alquiler más las reservas canceladas, sin la fianza. */
    public BigDecimal rentalTotal() {
        return price.add(usesCharge);
    }

    /** Lo que paga la empresa al alquilar, fianza incluida. */
    public BigDecimal total() {
        return rentalTotal().add(deposit);
    }
}
