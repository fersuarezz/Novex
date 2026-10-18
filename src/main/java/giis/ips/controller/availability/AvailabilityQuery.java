package giis.ips.controller.availability;

import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;


public record AvailabilityQuery(
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
        @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime time) {

    public boolean isComplete() {
        return date != null && time != null;
    }

    public LocalDateTime instant() {
        return LocalDateTime.of(date, time);
    }
}
