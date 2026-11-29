package giis.ips.repository.audit;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.audit.ActorRole;
import giis.ips.domain.model.audit.AuditAction;
import giis.ips.domain.model.audit.AuditDetails;
import giis.ips.domain.model.audit.AuditEntity;
import giis.ips.domain.model.audit.AuditEntryDto;
import giis.ips.domain.model.audit.AuditFilter;
import giis.ips.domain.model.audit.AuditModule;
import giis.ips.domain.model.audit.NewAuditEntry;
import giis.ips.domain.model.user.UserDto;
import giis.ips.service.audit.AuditDao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcAuditDao.class, MariaDbTestConfig.class})
@Sql(scripts = {"/schema.sql", "/sql/audit-test-data.sql"})
class JdbcAuditDaoTest {

    private static final PageRequest ALL = PageRequest.of(0, 50);

    @Autowired
    private AuditDao dao;

    @Autowired
    private JdbcTemplate jdbc;

    private List<Long> ids(AuditFilter filter) {
        return dao.find(filter, ALL).getContent().stream().map(AuditEntryDto::id).toList();
    }

    private List<Long> ids(Sort sort) {
        return dao.findAll(AuditFilter.NONE, sort).stream().map(AuditEntryDto::id).toList();
    }

    @Test
    void guardaUnaEntradaYLaDevuelveIgual() {
        long id = dao.insert(new NewAuditEntry(LocalDateTime.of(2026, 12, 1, 10, 0, 5), 1L, "Laura Garcia Lopez",
                List.of(ActorRole.ADMIN, ActorRole.CLIENT), AuditAction.RECEIPT_BATCH_EXPORTED, 7L,
                AuditDetails.of("bankCode", "2100", "receiptIds", List.of(1, 2), "total", new BigDecimal("60.50"),
                        "day", LocalDate.of(2026, 12, 1))));

        AuditEntryDto entry = dao.findAll(new AuditFilter(LocalDate.of(2026, 12, 1), null, null, null, null, null),
                Sort.unsorted()).get(0);

        assertEquals(new AuditEntryDto(id, LocalDateTime.of(2026, 12, 1, 10, 0, 5), 1L, "Laura Garcia Lopez",
                List.of(ActorRole.ADMIN, ActorRole.CLIENT), AuditModule.ECONOMIC, AuditAction.RECEIPT_BATCH_EXPORTED,
                AuditEntity.RECEIPT_BATCH, 7L,
                Map.of("bankCode", "2100", "receiptIds", "1, 2", "total", "60.50", "day", "2026-12-01")), entry);
        assertEquals(List.of("bankCode", "receiptIds", "total", "day"), List.copyOf(entry.details().keySet()));
    }

    @Test
    void unaAccionDelSistemaNoTieneUsuarioNiDetalles() {
        long id = dao.insert(new NewAuditEntry(LocalDateTime.of(2026, 12, 1, 0, 0), null, null,
                List.of(ActorRole.SYSTEM), AuditAction.ABSENCE_AUTO_REJECTED, 3L, AuditDetails.NONE));

        AuditEntryDto entry = dao.find(new AuditFilter(null, null, null, ActorRole.SYSTEM, AuditModule.STAFF, null), ALL)
                .getContent().get(0);

        assertEquals(id, entry.id());
        assertTrue(entry.bySystem());
        assertEquals(Map.of(), entry.details());
    }

    @Test
    void lasEntradasNoSePuedenModificarNiBorrar() {
        assertThrows(DataAccessException.class,
                () -> jdbc.update("UPDATE audit_log SET actor_name = 'Otro' WHERE id = 1"));
        assertThrows(DataAccessException.class, () -> jdbc.update("DELETE FROM audit_log WHERE id = 1"));
        assertEquals("Carla Soto Mora", jdbc.queryForObject("SELECT actor_name FROM audit_log WHERE id = 1", String.class));
    }

    @Test
    void unaAccionDelSistemaNoPuedeTenerUsuarioNiAlReves() {
        assertThrows(DataAccessException.class, () -> jdbc.update("INSERT INTO audit_log (occurred_at, actor_id,"
                + " actor_roles, module, action, entity_type) VALUES (NOW(), 1, 'SYSTEM', 'AUDIT', 'X', 'AUDIT_LOG')"));
        assertThrows(DataAccessException.class, () -> jdbc.update("INSERT INTO audit_log (occurred_at, actor_id,"
                + " actor_roles, module, action, entity_type) VALUES (NOW(), NULL, 'ADMIN', 'AUDIT', 'X', 'AUDIT_LOG')"));
    }

    @Test
    void noSePuedeBorrarAUnUsuarioQueApareceEnElRegistro() {
        assertThrows(DataAccessException.class, () -> jdbc.update("DELETE FROM `user` WHERE id = 4"));
    }

    @Test
    void sinFiltrosVieneTodoDeLoMasRecienteALoMasAntiguo() {
        assertEquals(List.of(5L, 4L, 3L, 2L, 1L), ids(AuditFilter.NONE));
    }

    @Test
    void lasFechasDelRangoEntranEnteras() {
        assertEquals(List.of(3L, 2L, 1L),
                ids(new AuditFilter(LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 3), null, null, null, null)));
        assertEquals(List.of(5L),
                ids(new AuditFilter(LocalDate.of(2026, 11, 30), null, null, null, null, null)));
        assertEquals(List.of(4L, 3L, 2L, 1L),
                ids(new AuditFilter(null, LocalDate.of(2026, 11, 29), null, null, null, null)));
    }

    @Test
    void filtraPorUsuarioRolModuloYAccion() {
        assertEquals(List.of(2L, 1L), ids(new AuditFilter(null, null, 4L, null, null, null)));
        // Laura es administradora y socia: sale buscando cualquiera de los dos roles
        assertEquals(List.of(4L, 2L, 1L), ids(new AuditFilter(null, null, null, ActorRole.CLIENT, null, null)));
        assertEquals(List.of(4L), ids(new AuditFilter(null, null, null, ActorRole.ADMIN, null, null)));
        assertEquals(List.of(3L), ids(new AuditFilter(null, null, null, ActorRole.SYSTEM, null, null)));
        assertEquals(List.of(2L), ids(new AuditFilter(null, null, null, null, AuditModule.BOOKINGS, null)));
        assertEquals(List.of(4L), ids(new AuditFilter(null, null, null, null, null, AuditAction.TICKET_CLOSED)));
    }

    @Test
    void losFiltrosSeCombinan() {
        assertEquals(List.of(1L), ids(new AuditFilter(LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 2), 4L,
                ActorRole.CLIENT, AuditModule.ECONOMIC, AuditAction.PASSES_PURCHASED)));
        // Una acción de otro módulo no da resultados
        assertEquals(List.of(), ids(new AuditFilter(null, null, null, null, AuditModule.ECONOMIC,
                AuditAction.TICKET_CLOSED)));
    }

    @Test
    void paginaYCuentaElTotalConLosFiltros() {
        Page<AuditEntryDto> second = dao.find(AuditFilter.NONE, PageRequest.of(1, 2));

        assertEquals(List.of(3L, 2L), second.getContent().stream().map(AuditEntryDto::id).toList());
        assertEquals(5, second.getTotalElements());
        assertEquals(3, second.getTotalPages());
        assertEquals(3, dao.find(new AuditFilter(null, null, null, ActorRole.CLIENT, null, null), PageRequest.of(0, 1))
                .getTotalElements());
    }

    @Test
    void ordenaPorCadaColumnaYDesempataPorLaMasReciente() {
        assertEquals(List.of(1L, 2L, 3L, 4L, 5L), ids(Sort.by(Sort.Direction.ASC, "occurredAt")));
        // El sistema (sin nombre) va delante; las dos de Carla, de la más reciente a la más antigua
        assertEquals(List.of(3L, 2L, 1L, 5L, 4L), ids(Sort.by(Sort.Direction.ASC, "actor")));
        // Los módulos van en el orden en que se declaran
        assertEquals(List.of(1L, 2L, 3L, 4L, 5L), ids(Sort.by(Sort.Direction.ASC, "module")));
        assertEquals(List.of(5L, 4L, 3L, 2L, 1L), ids(Sort.by(Sort.Direction.DESC, "module")));
        assertEquals(List.of(5L, 2L, 3L, 1L, 4L), ids(Sort.by(Sort.Direction.ASC, "action")));
        assertEquals(List.of(4L, 1L, 3L, 2L, 5L), ids(Sort.by(Sort.Direction.DESC, "entity")));
    }

    @Test
    void unaColumnaQueNoSePuedeOrdenarSeIgnora() {
        assertEquals(List.of(5L, 4L, 3L, 2L, 1L), ids(Sort.by("actor_name; DROP TABLE audit_log")));
        assertEquals(" ORDER BY a.occurred_at DESC, a.id DESC", JdbcAuditDao.orderBy(Sort.by("details")));
    }

    @Test
    void losUsuariosDelRegistroSonLosQueHanHechoAlgo() {
        assertEquals(List.of(new UserDto(4, "Carla", "Soto Mora", true), new UserDto(6, "Elisa", "Rey Sanz", true),
                new UserDto(1, "Laura", "Garcia Lopez", true)), dao.findActors());
    }

    @Test
    void lasPersonasSonTodosLosUsuariosAunqueNoHayanHechoNada() {
        assertEquals(List.of(1L, 4L, 5L, 6L), dao.findPeople().stream().map(UserDto::id).toList());
    }

    @Test
    void quienCambiaDeNombreODeBajaSigueEnLasPersonasConElNombreDelRegistro() {
        // Como al darse de baja un socio: su usuario queda anonimizado, pero el registro guarda su nombre
        jdbc.update("UPDATE `user` SET name = 'Socio', surname = 'dado de baja' WHERE id = 4");

        List<UserDto> carla = dao.findPeople().stream().filter(user -> user.id() == 4).toList();

        assertEquals(2, carla.size());
        assertTrue(carla.contains(new UserDto(4, "Socio", "dado de baja", true)));
        assertTrue(carla.contains(new UserDto(4, "Carla Soto Mora", "", true)));
    }

    @Test
    void lasListasDeLosDetallesSeLeenSeparadasPorComas() {
        AuditEntryDto compra = dao.findAll(new AuditFilter(null, null, null, null, null, AuditAction.PASSES_PURCHASED),
                Sort.unsorted()).get(0);

        // El importe conserva los decimales
        assertEquals(Map.of("passes", "POOL x2, OTHER x1", "total", "33.60"), compra.details());
    }
}
