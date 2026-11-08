package giis.ips.domain.model.dashboard;

import java.time.LocalDate;

public enum DashboardPeriod {
    WEEK, MONTH, YEAR;

    /**
     * Lo que va de periodo hasta {@code today} incluido: por petición del PO, un miércoles «esta semana» es de
     * lunes a miércoles, no la semana entera ni los últimos 7 días. Así no cuentan las reservas ya hechas para
     * los próximos días ni los cursos que aún no han empezado.
     */
    public DateRange rangeUpTo(LocalDate today) {
        LocalDate start = switch (this) {
            case WEEK -> today.minusDays(today.getDayOfWeek().getValue() - 1L);
            case MONTH -> today.withDayOfMonth(1);
            case YEAR -> today.withDayOfYear(1);
        };
        return new DateRange(start, today);
    }

    public LocalDate shift(LocalDate date, int steps) {
        return switch (this) {
            case WEEK -> date.plusWeeks(steps);
            case MONTH -> date.plusMonths(steps);
            case YEAR -> date.plusYears(steps);
        };
    }
}
