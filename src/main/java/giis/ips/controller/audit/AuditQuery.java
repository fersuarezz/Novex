package giis.ips.controller.audit;

import giis.ips.domain.model.audit.ActorRole;
import giis.ips.domain.model.audit.AuditAction;
import giis.ips.domain.model.audit.AuditFilter;
import giis.ips.domain.model.audit.AuditModule;
import jakarta.annotation.Nullable;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Filtros del registro tal como llegan en la URL. Todos son opcionales; un rango que acaba antes de empezar se ignora
 * y se avisa. El usuario llega por su seudónimo: el auditor no ve ni nombres ni ids de usuario.
 */
public record AuditQuery(
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
        String actor,
        ActorRole role,
        AuditModule module,
        AuditAction action) {

    public boolean invalidRange() {
        return from != null && to != null && from.isAfter(to);
    }

    /** @param actorId el usuario del seudónimo {@link #actor()}, si se filtra por uno */
    public AuditFilter filter(@Nullable Long actorId) {
        return invalidRange()
                ? new AuditFilter(null, null, actorId, role, module, action)
                : new AuditFilter(from, to, actorId, role, module, action);
    }

    public boolean hasActor() {
        return actor != null && !actor.isBlank();
    }

    /** Cuántos filtros hay puestos, para el contador del botón. */
    public int activeCount() {
        return params().size();
    }

    /**
     * Los filtros como parámetros de URL, para no perderlos al paginar, ordenar o exportar. Solo los que tienen valor.
     */
    public Map<String, String> params() {
        Map<String, String> params = new LinkedHashMap<>();
        put(params, "from", from);
        put(params, "to", to);
        put(params, "actor", hasActor() ? actor.trim() : null);
        put(params, "role", role);
        put(params, "module", module);
        put(params, "action", action);
        return params;
    }

    private static void put(Map<String, String> params, String name, Object value) {
        if (value != null) {
            params.put(name, value instanceof Enum<?> e ? e.name() : value.toString());
        }
    }
}
