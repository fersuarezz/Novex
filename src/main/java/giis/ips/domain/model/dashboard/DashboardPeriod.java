package giis.ips.domain.model.dashboard;

import java.time.LocalDate;

public enum DashboardPeriod {
    WEEK, MONTH, YEAR;

    public DateRange rangeContaining(LocalDate date) {
        switch (this) {
            case WEEK:
                LocalDate startOfWeek = date.minusDays(date.getDayOfWeek().getValue() - 1L);
                LocalDate endOfWeek = startOfWeek.plusDays(6);
                return new DateRange(startOfWeek, endOfWeek);
            case MONTH:
                LocalDate startOfMonth = date.withDayOfMonth(1);
                LocalDate endOfMonth = date.withDayOfMonth(date.lengthOfMonth());
                return new DateRange(startOfMonth, endOfMonth);
            case YEAR:
                LocalDate startOfYear = date.withDayOfYear(1);
                LocalDate endOfYear = date.withDayOfYear(date.lengthOfYear());
                return new DateRange(startOfYear, endOfYear);
            default:
                throw new IllegalArgumentException("Unsupported period: " + this);
        }
    }

    public LocalDate shift(LocalDate date, int steps) {
        return switch (this) {
            case WEEK -> date.plusWeeks(steps);
            case MONTH -> date.plusMonths(steps);
            case YEAR -> date.plusYears(steps);
        };
    }
}
