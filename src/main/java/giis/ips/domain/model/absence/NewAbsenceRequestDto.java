package giis.ips.domain.model.absence;

import java.time.LocalDate;

public record NewAbsenceRequestDto(
        AbsenceType type,
        LocalDate startDate,
        LocalDate endDate,
        long userId
) {}
