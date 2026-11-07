package giis.ips.domain.model.invoice;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Set;

public record NewInvoiceDto(

        @NotNull
        LocalDate issueDate,

        @NotNull
        LocalDate valueDate,

        @NotNull
        YearMonth period,

        @NotNull
        @NotBlank
        String concept,

        @NotNull
        BigDecimal amount,

        @NotNull
        Set<DayOfWeek> activeDays,

        @NotNull
        Long clientId,

        @NotNull
        Long eventId
) {
}
