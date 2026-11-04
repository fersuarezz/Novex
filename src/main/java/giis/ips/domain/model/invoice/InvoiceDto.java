package giis.ips.domain.model.invoice;

import jakarta.annotation.Nullable;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Set;

/**
 * Factura que se cobra a un cliente por un mes de un evento; es una línea del desglose de un recibo.
 *
 * @param period           mes que se cobra; anterior al de {@code issueDate} si es una cuota retroactiva
 * @param receiptId        recibo en cuyo desglose aparece
 * @param rejectedIntakeId cobro en el que el banco devolvió el recibo; {@code null} si no se ha devuelto
 */
public record InvoiceDto(
        long id,
        LocalDate issueDate,
        LocalDate valueDate,
        YearMonth period,
        String concept,
        BigDecimal amount,
        Set<DayOfWeek> activeDays,
        long clientId,
        long eventId,
        long receiptId,
        @Nullable Long rejectedIntakeId
) {}
