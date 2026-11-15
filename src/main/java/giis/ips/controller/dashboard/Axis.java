package giis.ips.controller.dashboard;

import giis.ips.domain.model.dashboard.CompareBy;
import giis.ips.domain.model.dashboard.ComparisonDto;
import giis.ips.domain.model.dashboard.ComparisonRequest;
import giis.ips.domain.model.dashboard.DashboardActivity;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.stream.Stream;

/**
 * Una dimensión por la que se parte el club y las opciones elegidas en ella: al comparar hay una; al explorar, dos
 * que se cruzan. Cada opción se identifica con un texto: el id de una instalación, el nombre de un tipo, una
 * actividad o un rango de fechas ({@code 2026-01-01_2026-01-31}).
 */
public record Axis(CompareBy dimension, List<String> picks) {

    static final String RANGE_SEPARATOR = "_";

    /** Sin repetidas, sin mal formadas y hasta el máximo que cabe en la paleta. */
    public static Axis of(CompareBy dimension, List<String> raw) {
        List<String> valid = (raw == null ? Stream.<String>empty() : raw.stream())
                .filter(value -> value != null && !value.isBlank())
                .filter(value -> isValid(dimension, value))
                .distinct().limit(ComparisonDto.MAX_SERIES).toList();
        return new Axis(dimension, valid);
    }

    public static String encode(DateRange range) {
        return range.from() + RANGE_SEPARATOR + range.to();
    }

    /** Los rangos elegidos, para pintar sus fechas; vacío si la dimensión no son periodos. */
    public List<DateRange> ranges() {
        return dimension == CompareBy.PERIOD ? picks.stream().map(Axis::parseRange).toList() : List.of();
    }

    /**
     * Dos dimensiones solo se cruzan si no se pisan: la misma dos veces no tiene sentido, y una instalación ya
     * dice su tipo.
     */
    public boolean crossesWith(Axis other) {
        return dimension != other.dimension
                && !(isFacilityOrType(dimension) && isFacilityOrType(other.dimension));
    }

    /** El elemento resultante de aplicar la opción elegida a otro: pisa solo lo que su dimensión decide. */
    public ComparisonRequest apply(ComparisonRequest base, String value) {
        DashboardFilter f = base.filter();
        return switch (dimension) {
            case FACILITY -> new ComparisonRequest(base.range(),
                    new DashboardFilter(Long.valueOf(value), f.facilityType(), f.activity()));
            case TYPE -> new ComparisonRequest(base.range(), new DashboardFilter(null, value, f.activity()));
            case ACTIVITY -> new ComparisonRequest(base.range(),
                    new DashboardFilter(f.facilityId(), f.facilityType(), DashboardActivity.valueOf(value)));
            case PERIOD -> new ComparisonRequest(parseRange(value), f);
        };
    }

    private static boolean isFacilityOrType(CompareBy dimension) {
        return dimension == CompareBy.FACILITY || dimension == CompareBy.TYPE;
    }

    private static boolean isValid(CompareBy dimension, String value) {
        try {
            switch (dimension) {
                case FACILITY -> Long.valueOf(value);
                case ACTIVITY -> DashboardActivity.valueOf(value);
                case PERIOD -> parseRange(value);
                case TYPE -> { /* cualquier nombre: el servicio comprueba que el tipo existe */ }
            }
            return true;
        } catch (IllegalArgumentException | DateTimeParseException e) { // id que no es número, actividad o fecha inválidas
            return false;
        }
    }

    private static DateRange parseRange(String value) {
        String[] parts = value.split(RANGE_SEPARATOR, -1);
        if (parts.length != 2) {
            throw new IllegalArgumentException("Rango mal formado: " + value);
        }
        return new DateRange(LocalDate.parse(parts[0]), LocalDate.parse(parts[1]));
    }
}
