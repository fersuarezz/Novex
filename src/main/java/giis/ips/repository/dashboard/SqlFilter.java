package giis.ips.repository.dashboard;

import giis.ips.domain.model.dashboard.DashboardFilter;

import java.util.ArrayList;
import java.util.List;

/**
 * Traduce un {@link DashboardFilter} a condiciones SQL con parámetros. Las columnas las elige cada consulta,
 * porque no todas filtran sobre la misma tabla.
 *
 * @param sql  condiciones que empiezan por {@code " AND "}, o cadena vacía si no hay filtros
 * @param args valores de los {@code ?} de {@code sql}, en orden
 */
record SqlFilter(String sql, List<Object> args) {

    /** Filtro sobre una instalación: por su id y por su tipo. */
    static SqlFilter onFacility(DashboardFilter filter, String idColumn, String typeColumn) {
        StringBuilder sql = new StringBuilder();
        List<Object> args = new ArrayList<>();
        if (filter.facilityId() != null) {
            sql.append(" AND ").append(idColumn).append(" = ?");
            args.add(filter.facilityId());
        }
        if (filter.facilityType() != null) {
            sql.append(" AND ").append(typeColumn).append(" = ?");
            args.add(filter.facilityType());
        }
        return new SqlFilter(sql.toString(), args);
    }

    /** Filtro sobre algo que solo tiene tipo de instalación, como un bono. */
    static SqlFilter onFacilityType(DashboardFilter filter, String typeColumn) {
        return filter.facilityType() == null
                ? new SqlFilter("", List.of())
                : new SqlFilter(" AND " + typeColumn + " = ?", List.of(filter.facilityType()));
    }

    /** Parámetros de la consulta completa: primero {@code before}, luego los del filtro. */
    Object[] argsAfter(Object... before) {
        List<Object> all = new ArrayList<>(List.of(before));
        all.addAll(args);
        return all.toArray();
    }
}
