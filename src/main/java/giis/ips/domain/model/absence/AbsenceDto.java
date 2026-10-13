package giis.ips.domain.model.absence;

import java.time.LocalDate;

public record AbsenceDto(long userId, LocalDate startDate, int days) {}