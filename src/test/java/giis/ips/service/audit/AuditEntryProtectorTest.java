package giis.ips.service.audit;

import giis.ips.domain.model.audit.ActorRole;
import giis.ips.domain.model.audit.AuditAction;
import giis.ips.domain.model.audit.AuditEntryDto;
import giis.ips.domain.model.user.UserDto;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AuditEntryProtectorTest {

    private static final Pseudonymizer PSEUDONYMS = new Pseudonymizer("clave-de-pruebas");
    private static final PeopleDirectory PEOPLE = PSEUDONYMS.directory(List.of(
            new UserDto(1, "Laura", "García López", true),
            new UserDto(2, "Carlos", "Martínez Ruiz", true),
            new UserDto(4, "Carla", "Soto Mora", true),
            new UserDto(5, "Dario", "Lara Cano", true)));

    private static AuditEntryDto entry(Long actorId, String actorName, AuditAction action, Long entityId,
                                       String... details) {
        Map<String, String> map = new LinkedHashMap<>();
        for (int i = 0; i < details.length; i += 2) {
            map.put(details[i], details[i + 1]);
        }
        return new AuditEntryDto(1, LocalDateTime.of(2026, 11, 2, 9, 0), actorId, actorName,
                actorId == null ? List.of(ActorRole.SYSTEM) : List.of(ActorRole.ADMIN), action.module(), action,
                action.entity(), entityId, map);
    }

    private static String of(long id) {
        return PSEUDONYMS.of(id);
    }

    @Test
    void quienHaceLaAccionApareceConSuSeudonimoYElSistemaSinNombre() {
        assertEquals(of(1), AuditEntryProtector.protect(
                entry(1L, "Laura García López", AuditAction.TEAM_CREATED, 3L), PEOPLE).actorName());
        assertNull(AuditEntryProtector.protect(
                entry(null, null, AuditAction.TICKET_ASSIGNED, 3L), PEOPLE).actorName());
    }

    @Test
    void unNombreConSuIdQuedaUnaVezYConElSeudonimoDelId() {
        AuditEntryDto cancelada = entry(null, null, AuditAction.BOOKING_CANCELLED_BY_COURSE, 20L,
                "courseId", "2", "clientId", "4", "client", "Carla Soto Mora", "facility", "Piscina");

        assertEquals(Map.of("courseId", "2", "client", of(4), "facility", "Piscina"),
                AuditEntryProtector.protect(cancelada, PEOPLE).details());
    }

    @Test
    void unIdDeUsuarioSueltoSeCambiaPorSuSeudonimo() {
        AuditEntryDto promocion = entry(null, null, AuditAction.COURSE_WAITLIST_PROMOTED, 2L,
                "subscriptionId", "9", "clientId", "5");

        assertEquals(Map.of("subscriptionId", "9", "clientId", of(5)),
                AuditEntryProtector.protect(promocion, PEOPLE).details());
    }

    @Test
    void enUnaReasignacionSeVenLosDosEmpleadosPorSuSeudonimo() {
        AuditEntryDto reasignada = entry(1L, "Laura García López", AuditAction.TICKET_REASSIGNED, 7L,
                "previousAssignee", "Carlos Martínez Ruiz", "previousAssigneeId", "2",
                "newAssignee", "Laura García López", "newAssigneeId", "1");

        assertEquals(Map.of("previousAssignee", of(2), "newAssignee", of(1)),
                AuditEntryProtector.protect(reasignada, PEOPLE).details());
    }

    @Test
    void elNombreDeUnEmpleadoLlevaElSeudonimoDeSuIdYElIdNoSeEnseña() {
        AuditEntryDto alta = entry(1L, "Laura García López", AuditAction.EMPLOYEE_CREATED, 2L,
                "name", "Carlos Martínez Ruiz", "nif", "12345678Z", "email", "carlos@example.com", "instructor", "true");

        AuditEntryDto seen = AuditEntryProtector.protect(alta, PEOPLE);

        assertNull(seen.entityId());
        assertEquals(Map.of("name", of(2), "nif", "***4567**", "email", "c***@example.com", "instructor", "true"),
                seen.details());
    }

    @Test
    void elNombreDeUnCursoODeUnaInstalacionNoSeToca() {
        AuditEntryDto curso = entry(1L, "Laura García López", AuditAction.COURSE_CREATED, 2L,
                "name", "Natación", "instructor", "Carlos Martínez Ruiz");

        assertEquals(Map.of("name", "Natación", "instructor", of(2)),
                AuditEntryProtector.protect(curso, PEOPLE).details());
        assertEquals(2L, AuditEntryProtector.protect(curso, PEOPLE).entityId());
    }

    @Test
    void losAcompanantesDeUnaReservaVanCadaUnoConSuSeudonimo() {
        AuditEntryDto reserva = entry(4L, "Carla Soto Mora", AuditAction.BOOKING_CREATED, 20L,
                "partners", "Dario Lara Cano, Laura García López", "partnerNifs", "44444444A, 12345678Z");

        assertEquals(Map.of("partners", of(5) + ", " + of(1), "partnerNifs", "***4444**, ***4567**"),
                AuditEntryProtector.protect(reserva, PEOPLE).details());
    }

    @Test
    void enUnComentarioSeCambianLosNombresYSeOcultanLosTelefonos() {
        AuditEntryDto comentario = entry(2L, "Carlos Martínez Ruiz", AuditAction.TICKET_COMMENTED, 7L,
                "comment", "Lo vio Carla Soto Mora, su teléfono es 600123456");

        assertEquals("Lo vio " + of(4) + ", su teléfono es ******456",
                AuditEntryProtector.protect(comentario, PEOPLE).details().get("comment"));
    }

    @Test
    void quienTieneVariosNombresRegistradosLlevaSiempreSuSeudonimo() {
        // Su usuario ya anonimizado y el nombre que tenía en el registro
        PeopleDirectory people = PSEUDONYMS.directory(List.of(
                new UserDto(4, "Socio", "dado de baja", false), new UserDto(4, "Carla Soto Mora", "", false),
                new UserDto(5, "Dario", "Lara Cano", true), new UserDto(5, "Dario", "Lara Cano", true)));

        assertEquals("Avisar a " + of(4) + " y a " + of(5),
                people.replaceNames("Avisar a Carla Soto Mora y a Dario Lara Cano"));
        assertEquals(of(5), people.ofName("Dario Lara Cano"));
    }

    @Test
    void deUnaCuentaDeAuditorSoloSeVeElSeudonimoNoSuId() {
        AuditEntryDto creada = AuditEntryProtector.protect(entry(1L, "Laura García López",
                AuditAction.AUDITOR_ACCOUNT_CREATED, 5L, "auditorId", "5", "expiresOn", "2027-01-31"), PEOPLE);

        assertNull(creada.entityId());
        assertEquals(Map.of("auditorId", of(5), "expiresOn", "2027-01-31"), creada.details());
    }
}
