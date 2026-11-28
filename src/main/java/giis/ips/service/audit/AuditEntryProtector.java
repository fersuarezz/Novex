package giis.ips.service.audit;

import giis.ips.domain.model.audit.AuditAction;
import giis.ips.domain.model.audit.AuditEntity;
import giis.ips.domain.model.audit.AuditEntryDto;
import jakarta.annotation.Nullable;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Lo que ve y exporta el auditor de una entrada del registro, sin datos personales. El registro los guarda completos.
 * <ul>
 *     <li>Identificadores directos (DNI, NIE, IBAN, correo, teléfono): ocultos, con {@link PersonalDataMasker}.</li>
 *     <li>Personas: su seudónimo en lugar del nombre y del id de usuario, tanto de quien hizo la acción como de los
 *     datos que nombran a alguien (el socio de una reserva, el empleado asignado...). Si un dato trae el nombre y el
 *     id de la misma persona, queda solo uno, con el seudónimo.</li>
 *     <li>Textos libres (comentarios, descripciones, motivos): el nombre completo de cualquier persona del club,
 *     cambiado por su seudónimo.</li>
 * </ul>
 */
public final class AuditEntryProtector {

    /** Datos que guardan el id de un usuario. */
    static final Set<String> USER_ID_KEYS = Set.of("clientId", "employeeId", "requesterId", "previousAssigneeId",
            "newAssigneeId", "actorId", "auditorId");
    /** Datos con el nombre de una persona y el dato con su id, si lo hay. */
    static final Map<String, String> NAME_KEYS = Map.of(
            "client", "clientId",
            "employee", "employeeId",
            "previousAssignee", "previousAssigneeId",
            "newAssignee", "newAssigneeId");

    private AuditEntryProtector() {
    }

    public static AuditEntryDto protect(AuditEntryDto entry, PeopleDirectory people) {
        String actor = entry.bySystem() ? null : people.of(entry.actorId());
        // El id de un empleado, de un socio o de un auditor es su id de usuario: no se enseña, ya aparece su seudónimo como autor
        // de la acción o en uno de sus datos
        boolean isPerson = entry.entityType() == AuditEntity.EMPLOYEE || entry.entityType() == AuditEntity.CLIENT
                || entry.entityType() == AuditEntity.AUDITOR;
        Long entityId = isPerson ? null : entry.entityId();

        Map<String, String> details = new LinkedHashMap<>();
        entry.details().forEach((key, value) -> {
            if (USER_ID_KEYS.contains(key) && hasNameFor(entry, key)) {
                return;
            }
            details.put(key, protect(entry, key, value, people));
        });
        return entry.withPersonalData(actor, entityId, details);
    }

    @Nullable
    private static String protect(AuditEntryDto entry, String key, @Nullable String value, PeopleDirectory people) {
        if (value == null || value.isEmpty()) {
            return value;
        }
        if (USER_ID_KEYS.contains(key)) {
            Long id = parseId(value);
            return id == null ? PersonalDataMasker.mask(key, value) : people.of(id);
        }
        if (NAME_KEYS.containsKey(key)) {
            Long id = parseId(entry.details().get(NAME_KEYS.get(key)));
            return id == null ? people.ofName(value) : people.of(id);
        }
        if (isEmployeeName(entry, key)) {
            return entry.entityId() == null ? people.ofName(value) : people.of(entry.entityId());
        }
        if (entry.action() == AuditAction.COURSE_CREATED && "instructor".equals(key)) {
            return people.ofName(value);
        }
        if (entry.action() == AuditAction.BOOKING_CREATED && "partners".equals(key)) {
            return Arrays.stream(value.split(",\\s*")).map(people::ofName).collect(Collectors.joining(", "));
        }
        return people.replaceNames(PersonalDataMasker.mask(key, value));
    }

    /** En las acciones sobre un empleado, "name" y "newName" son su nombre (en las demás, el de un curso o una instalación). */
    private static boolean isEmployeeName(AuditEntryDto entry, String key) {
        return entry.entityType() == AuditEntity.EMPLOYEE && ("name".equals(key) || "newName".equals(key));
    }

    private static boolean hasNameFor(AuditEntryDto entry, String idKey) {
        return NAME_KEYS.entrySet().stream()
                .anyMatch(name -> name.getValue().equals(idKey) && entry.details().containsKey(name.getKey()));
    }

    @Nullable
    private static Long parseId(@Nullable String value) {
        if (value == null) {
            return null;
        }
        try {
            return Long.valueOf(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
