package giis.ips.service.dashboard.kpi;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** Vistas de detalle a las que llevan los KPIs al pulsarlos. Se centralizan para cambiarlas en un solo sitio. */
final class Paths {

    static final String TICKETS = "/tickets";
    static final String COURSES = "/courses";
    static final String FACILITIES = "/facilities";

    private Paths() {
    }

    static String ticketsWithStatus(String status) {
        return TICKETS + "?status=" + encode(status);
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
