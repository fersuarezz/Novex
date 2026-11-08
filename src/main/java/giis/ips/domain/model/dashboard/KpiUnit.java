package giis.ips.domain.model.dashboard;

public enum KpiUnit {
    COUNT,
    /** Minutos enteros; la vista los muestra como horas y minutos (1h 35min). */
    DURATION,
    EUR,
    /** Porcentaje entero (47 = 47 %). */
    PERCENT
}
