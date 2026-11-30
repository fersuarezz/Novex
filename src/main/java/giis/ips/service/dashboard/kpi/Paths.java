package giis.ips.service.dashboard.kpi;

import giis.ips.domain.model.dashboard.DateRange;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** Vistas de detalle a las que llevan los KPIs al pulsarlos. Se centralizan para cambiarlas en un solo sitio. */
final class Paths {

    static final String TICKETS = "/tickets";
    static final String COURSES = "/courses";
    static final String FACILITIES = "/facilities";
    static final String RENTALS = "/rentals";

    private Paths() {
    }

    /** Listado de incidencias filtrado por su fecha de apertura, con los mismos días que el periodo del dashboard. */
    static String ticketsOpenedIn(DateRange range) {
        return TICKETS + "?from=" + range.from() + "&to=" + range.to();
    }

    static String facility(long facilityId) {
        return FACILITIES + "/" + facilityId;
    }

    static String facilitiesOfType(String facilityType) {
        return FACILITIES + "?type=" + encode(facilityType);
    }

    /** Los tipos de instalación son datos de la tabla {@code facility_type}: pueden traer espacios o acentos. */
    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
