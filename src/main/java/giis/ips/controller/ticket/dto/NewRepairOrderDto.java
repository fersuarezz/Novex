package giis.ips.controller.ticket.dto;

import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

public record NewRepairOrderDto(
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startsAt,
        Integer estimatedHours,
        String actions
) {
}
