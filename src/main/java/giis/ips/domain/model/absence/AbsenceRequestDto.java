package giis.ips.domain.model.absence;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record AbsenceRequestDto(
        Long id,
        AbsenceType type,
        LocalDate startDate,
        LocalDate endDate,
        int days,
        AbsenceStatus status,
        String resolutionReason,
        LocalDateTime createdAt,
        LocalDateTime resolvedAt,
        long userId,
        Long approverId
) {}