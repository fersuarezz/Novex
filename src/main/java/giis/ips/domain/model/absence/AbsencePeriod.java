package giis.ips.domain.model.absence;

import java.time.LocalDate;
import java.time.Month;

public record AbsencePeriod(LocalDate start, LocalDate end) {

    public static AbsencePeriod containing(LocalDate date) {
        int startYear = date.getMonth() == Month.JANUARY ? date.getYear() - 1 : date.getYear();
        LocalDate start = LocalDate.of(startYear, Month.FEBRUARY, 1);
        return new AbsencePeriod(start, start.plusYears(1).minusDays(1));
    }

    public boolean contains(LocalDate date) {
        return !date.isBefore(start) && !date.isAfter(end);
    }
}