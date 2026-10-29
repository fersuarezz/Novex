package giis.ips.domain.model.course;

import jakarta.annotation.Nullable;

import java.time.LocalDateTime;

public record CourseSubscriptionDto(
        long id,
        long courseId,
        long clientId,
        SubscriptionStatus status,
        LocalDateTime createdAt,
        @Nullable LocalDateTime cancelledAt
) {}
