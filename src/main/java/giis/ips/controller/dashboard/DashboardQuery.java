package giis.ips.controller.dashboard;

import giis.ips.domain.model.dashboard.CompareBy;
import giis.ips.domain.model.dashboard.ComparisonDto;
import giis.ips.domain.model.dashboard.DashboardActivity;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DashboardPeriod;
import giis.ips.domain.model.dashboard.DateRange;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Parámetros opcionales del dashboard: sin ellos se muestra el mes en curso de todo el club. Al comparar,
 * {@code activity} y {@code facilityType} limitan a todos los elementos a la vez.
 *
 * @param period  periodo en curso; si viene, manda sobre {@code from} y {@code to}
 * @param from    inicio de un rango propio; solo cuenta si viene también {@code to} y no hay {@code period}
 * @param to      fin de un rango propio (incluido)
 * @param mode    {@code compare} para el modo comparación; cualquier otra cosa es el dashboard normal
 * @param by      al comparar, por qué se parte (instalaciones, tipos o actividad); sin él, bonos frente a cursillos
 * @param pick    al comparar, los elementos elegidos: ids de instalación, nombres de tipo o actividades, según {@code by}
 */
public record DashboardQuery(
        DashboardPeriod period,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
        Long facilityId,
        String facilityType,
        DashboardActivity activity,
        String mode,
        CompareBy by,
        List<String> pick) {

    static final DashboardPeriod DEFAULT_PERIOD = DashboardPeriod.MONTH;
    static final String COMPARE_MODE = "compare";
    static final CompareBy DEFAULT_COMPARE_BY = CompareBy.ACTIVITY;

    public DashboardPeriod periodOrDefault() {
        return period != null ? period : DEFAULT_PERIOD;
    }

    public DashboardFilter filter() {
        return new DashboardFilter(facilityId, facilityType, activity);
    }

    public boolean comparing() {
        return COMPARE_MODE.equals(mode);
    }

    /** El rango propio, si se eligió uno válido en lugar de un periodo. */
    public Optional<DateRange> customRange() {
        boolean chosen = period == null && from != null && to != null;
        return chosen && !from.isAfter(to) ? Optional.of(new DateRange(from, to)) : Optional.empty();
    }

    /** Se pidió un rango propio pero acaba antes de empezar: se ignora y se avisa. */
    public boolean invalidRange() {
        return period == null && from != null && to != null && from.isAfter(to);
    }

    public CompareBy compareByOrDefault() {
        return by != null ? by : DEFAULT_COMPARE_BY;
    }

    /**
     * Las opciones elegidas, sin repetidas ni mal formadas y hasta el máximo que cabe en la paleta. Sin haber
     * elegido por qué partir, entrar en comparar ya muestra algo: bonos frente a cursillos.
     */
    public List<String> picks() {
        if (by == null) {
            return Arrays.stream(DashboardActivity.values()).map(Enum::name).toList();
        }
        return (pick == null ? Stream.<String>empty() : pick.stream())
                .filter(value -> value != null && !value.isBlank())
                .filter(value -> isValidPick(by, value))
                .distinct().limit(ComparisonDto.MAX_SERIES).toList();
    }

    /** Un filtro por cada opción elegida, con la actividad y el tipo del filtro normal como límite. */
    public List<DashboardFilter> comparedFilters() {
        CompareBy dimension = compareByOrDefault();
        return picks().stream().map(value -> switch (dimension) {
            case FACILITY -> new DashboardFilter(Long.valueOf(value), facilityType, activity);
            case TYPE -> new DashboardFilter(null, value, activity);
            case ACTIVITY -> new DashboardFilter(null, facilityType, DashboardActivity.valueOf(value));
        }).toList();
    }

    private static boolean isValidPick(CompareBy dimension, String value) {
        try {
            switch (dimension) {
                case FACILITY -> Long.valueOf(value);
                case ACTIVITY -> DashboardActivity.valueOf(value);
                case TYPE -> { /* cualquier nombre: el servicio comprueba que el tipo existe */ }
            }
            return true;
        } catch (IllegalArgumentException e) { // un id que no es un número o una actividad desconocida
            return false;
        }
    }
}
