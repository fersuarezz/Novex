package giis.ips.controller.dashboard;

import giis.ips.domain.model.dashboard.CompareBy;
import giis.ips.domain.model.dashboard.DashboardActivity;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DashboardPeriod;
import giis.ips.domain.model.dashboard.DateRange;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Parámetros opcionales del dashboard: sin ellos se muestra el mes en curso de todo el club. Al comparar o explorar,
 * {@code activity}, {@code facilityType} y {@code facilityId} limitan a todos los elementos a la vez.
 *
 * @param period  periodo en curso; si viene, manda sobre {@code from} y {@code to}
 * @param from    inicio de un rango propio; solo cuenta si viene también {@code to} y no hay {@code period}
 * @param to      fin de un rango propio (incluido)
 * @param mode    {@code compare} (comparar) o {@code explore} (explorar); cualquier otra cosa es el resumen
 * @param by      por qué se parte (instalaciones, tipos, actividad o periodos); es el eje de las filas al explorar
 * @param pick    las opciones elegidas en {@code by}, según su dimensión
 * @param by2     solo al explorar: la segunda dimensión, que se cruza con la primera; sin ella no hay columnas
 * @param pick2   las opciones elegidas en {@code by2}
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
        List<String> pick,
        CompareBy by2,
        List<String> pick2) {

    static final DashboardPeriod DEFAULT_PERIOD = DashboardPeriod.MONTH;
    static final String COMPARE_MODE = "compare";
    static final String EXPLORE_MODE = "explore";

    public DashboardPeriod periodOrDefault() {
        return period != null ? period : DEFAULT_PERIOD;
    }

    public DashboardFilter filter() {
        return new DashboardFilter(facilityId, facilityType, activity);
    }

    public boolean comparing() {
        return COMPARE_MODE.equals(mode);
    }

    public boolean exploring() {
        return EXPLORE_MODE.equals(mode);
    }

    /** El nombre de la vista, tal como viaja en la URL. */
    public String modeOrDefault() {
        return comparing() ? COMPARE_MODE : exploring() ? EXPLORE_MODE : "filter";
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

    /** La dimensión principal con sus opciones, o vacío si no se ha elegido ninguna dimensión aún. */
    public Optional<Axis> rows() {
        return by == null ? Optional.empty() : Optional.of(Axis.of(by, pick));
    }

    /** La segunda dimensión, solo si se cruza con la primera sin pisarla. */
    public Optional<Axis> cols() {
        if (by2 == null || by == null) {
            return Optional.empty();
        }
        Axis second = Axis.of(by2, pick2);
        return second.crossesWith(Axis.of(by, pick)) ? Optional.of(second) : Optional.empty();
    }
}
