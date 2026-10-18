package giis.ips.repository.absence;

import java.time.LocalDate;

public record AbsenceRequestEntity(long userId, LocalDate startDate, int days) {}