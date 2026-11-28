package giis.ips.service.audit;

import giis.ips.domain.model.audit.ActorRole;
import giis.ips.domain.model.audit.AuditAction;
import giis.ips.domain.model.audit.AuditActor;
import giis.ips.domain.model.audit.AuditDetails;
import giis.ips.domain.model.audit.NewAuditEntry;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.service.user.UserDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;

@ExtendWith(MockitoExtension.class)
class AuditLogImplTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 18, 10, 30, 15, 123_456_789);
    private static final UserDto LAURA = new UserDto(1, "Laura", "García López", true);

    @Mock
    private AuditDao auditDao;
    @Mock
    private UserDao userDao;
    @Mock
    private CurrentUser currentUser;

    private AuditLogImpl auditLog;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneId.of("UTC"));
        auditLog = new AuditLogImpl(auditDao, userDao, currentUser, clock);
    }

    private NewAuditEntry inserted() {
        ArgumentCaptor<NewAuditEntry> captor = ArgumentCaptor.forClass(NewAuditEntry.class);
        verify(auditDao).insert(captor.capture());
        return captor.getValue();
    }

    @Test
    void guardaQuienLaHaceConSuNombreYSusRolesDeEseMomento() {
        when(userDao.getById(1)).thenReturn(Optional.of(LAURA));
        when(userDao.getRoles(1)).thenReturn(Set.of(Role.CLIENT, Role.ADMIN));
        AuditDetails details = AuditDetails.of("total", 30);

        auditLog.record(AuditActor.user(1), AuditAction.PASSES_PURCHASED, 7L, details);

        assertEquals(new NewAuditEntry(NOW.withNano(0), 1L, "Laura García López",
                        List.of(ActorRole.ADMIN, ActorRole.CLIENT), AuditAction.PASSES_PURCHASED, 7L, details),
                inserted());
        verifyNoInteractions(currentUser);
    }

    @Test
    void elUsuarioActualEsElDeLaSesion() {
        when(currentUser.id()).thenReturn(Optional.of(1L));
        when(userDao.getById(1)).thenReturn(Optional.of(LAURA));
        when(userDao.getRoles(1)).thenReturn(Set.of(Role.ADMIN));

        auditLog.record(AuditActor.CURRENT_USER, AuditAction.COURSE_CREATED, 3L, AuditDetails.NONE);

        NewAuditEntry entry = inserted();
        assertEquals(1L, entry.actorId());
        assertEquals(List.of(ActorRole.ADMIN), entry.actorRoles());
    }

    @Test
    void sinSesionLaAccionEsDelSistema() {
        when(currentUser.id()).thenReturn(Optional.empty());

        auditLog.record(AuditActor.CURRENT_USER, AuditAction.COURSE_CREATED, 3L, AuditDetails.NONE);

        NewAuditEntry entry = inserted();
        assertNull(entry.actorId());
        assertNull(entry.actorName());
        assertEquals(List.of(ActorRole.SYSTEM), entry.actorRoles());
    }

    @Test
    void lasAccionesAutomaticasSonDelSistema() {
        auditLog.record(AuditActor.SYSTEM, AuditAction.COURSE_WAITLIST_PROMOTED, 9L, AuditDetails.of("courseId", 2));

        NewAuditEntry entry = inserted();
        assertNull(entry.actorId());
        assertEquals(List.of(ActorRole.SYSTEM), entry.actorRoles());
        assertEquals(AuditAction.COURSE_WAITLIST_PROMOTED, entry.action());
        assertEquals(9L, entry.entityId());
        verifyNoInteractions(userDao);
    }

    @Test
    void unUsuarioQueNoExisteEsUnErrorYNoSeGuardaNada() {
        when(userDao.getById(99)).thenReturn(Optional.empty());

        assertThrows(IllegalStateException.class,
                () -> auditLog.record(AuditActor.user(99), AuditAction.BOOKING_CREATED, 1L, AuditDetails.NONE));
        verify(auditDao, never()).insert(any());
    }
}
