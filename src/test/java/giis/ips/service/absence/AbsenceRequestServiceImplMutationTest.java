package giis.ips.service.absence;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.model.absence.AbsenceRequestDto;
import giis.ips.domain.model.absence.AbsenceStatus;
import giis.ips.domain.model.absence.AbsenceType;
import giis.ips.domain.model.absence.NewAbsenceRequestDto;
import giis.ips.domain.model.audit.AuditAction;
import giis.ips.domain.model.audit.AuditActor;
import giis.ips.domain.model.audit.AuditDetails;
import giis.ips.domain.model.employee.EmployeeDto;
import giis.ips.domain.model.workday.WorkdayDto;
import giis.ips.domain.model.workday.WorkdayType;
import giis.ips.service.audit.AuditLog;
import giis.ips.service.course.CourseDao;
import giis.ips.service.course.CourseService;
import giis.ips.service.employee.EmployeeDao;
import giis.ips.service.workday.WorkdayDao;
import giis.ips.util.CoverageCalculator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AbsenceRequestServiceImplMutationTest {

    private static final Set<DayOfWeek> LUNES_A_VIERNES = Set.of(
            DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY);
    private static final long CARLOS_ID = 2L;
    private static final long MARTA_ID = 3L;
    private static final long TEAM_ID = 1L;
    private static final long ADMIN_ID = 1L;
    private static final Clock HOY = Clock.fixed(
            LocalDate.of(2026, 10, 16).atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
    private static final LocalDate LUNES = LocalDate.of(2026, 10, 19);
    private static final LocalDate VIERNES = LocalDate.of(2026, 10, 23);
    private static final LocalDate DOMINGO = LocalDate.of(2026, 10, 25);

    @Mock private AuditLog auditLog;
    @Mock private EmployeeDao employeeDao;
    @Mock private WorkdayDao workdayDao;
    @Mock private AbsenceRequestDao absenceRequestDao;
    @Mock private CourseDao courseDao;
    @Mock private CourseService courseService;

    private AbsenceRequestServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AbsenceRequestServiceImpl(employeeDao, workdayDao, absenceRequestDao, courseDao, courseService,
                new CoverageCalculator(LocalTime.of(7, 0), LocalTime.of(22, 0), 8, 4), HOY, auditLog);
    }

    @Test
    void unaSolicitudConFinDeSemanaEnElRangoSeAuditaYLosDiasSinTurnoNoRequierenCobertura()
            throws ApplicationException {
        NewAbsenceRequestDto dto = new NewAbsenceRequestDto(AbsenceType.VACATION, LUNES, DOMINGO, CARLOS_ID);
        when(employeeDao.getActiveById(CARLOS_ID)).thenReturn(Optional.of(empleado(CARLOS_ID, TEAM_ID)));
        when(workdayDao.getActiveBetween(List.of(CARLOS_ID), LUNES, DOMINGO))
                .thenReturn(List.of(jornada(1L, CARLOS_ID)));
        // Solo trabajan de lunes a viernes: el sábado y el domingo no hay turno que cubrir
        when(employeeDao.findActiveTeammateIds(TEAM_ID, CARLOS_ID)).thenReturn(List.of(MARTA_ID));
        when(absenceRequestDao.findOverlapping(List.of(MARTA_ID), AbsenceStatus.APPROVED, LUNES, DOMINGO))
                .thenReturn(List.of());
        when(workdayDao.getActiveBetween(List.of(MARTA_ID), LUNES, DOMINGO)).thenReturn(List.of(jornada(2L, MARTA_ID)));
        when(absenceRequestDao.insert(dto, 5, AbsenceStatus.PENDING, null)).thenReturn(7L);

        assertEquals(AbsenceStatus.PENDING, service.createAbsenceRequest(dto).status());

        verify(auditLog).record(AuditActor.user(CARLOS_ID), AuditAction.ABSENCE_REQUESTED, 7L, AuditDetails.of(
                "type", AbsenceType.VACATION, "startDate", LUNES, "endDate", DOMINGO, "days", 5,
                "status", AbsenceStatus.PENDING, "denialReason", null));
    }

    @Test
    void cancelarYRechazarQuedanAuditados() throws ApplicationException {
        when(absenceRequestDao.cancel(7L, CARLOS_ID)).thenReturn(true);
        service.cancel(7L, CARLOS_ID);
        verify(auditLog).record(AuditActor.user(CARLOS_ID), AuditAction.ABSENCE_CANCELLED, 7L, AuditDetails.NONE);

        when(absenceRequestDao.findById(8L))
                .thenReturn(Optional.of(guardada(8L, CARLOS_ID, AbsenceStatus.PENDING)));
        when(employeeDao.getActiveById(CARLOS_ID)).thenReturn(Optional.of(empleado(CARLOS_ID, null)));
        when(absenceRequestDao.resolve(8L, AbsenceStatus.REJECTED, "Temporada alta", ADMIN_ID)).thenReturn(true);
        service.reject(8L, ADMIN_ID, "Temporada alta");
        verify(auditLog).record(AuditActor.user(ADMIN_ID), AuditAction.ABSENCE_REJECTED, 8L, AuditDetails.of(
                "requesterId", CARLOS_ID, "type", AbsenceType.VACATION, "startDate", LUNES, "endDate", VIERNES,
                "reason", "Temporada alta"));
    }

    @Test
    void soloSeResuelvenLasSolicitudesPendientes() {
        // Ya aprobada: aunque el empleado esté activo, ni se rechaza ni se aprueba
        when(absenceRequestDao.findById(8L))
                .thenReturn(Optional.of(guardada(8L, CARLOS_ID, AbsenceStatus.APPROVED)));
        lenient().when(employeeDao.getActiveById(CARLOS_ID)).thenReturn(Optional.of(empleado(CARLOS_ID, null)));
        lenient().when(absenceRequestDao.resolve(anyLong(), any(), any(), any())).thenReturn(true);

        assertEquals("absencerequest.notFound",
                assertThrows(ApplicationException.class, () -> service.reject(8L, ADMIN_ID, "x")).getKey());
        assertEquals("absencerequest.notFound",
                assertThrows(ApplicationException.class, () -> service.approve(8L, ADMIN_ID, "x")).getKey());
        verify(absenceRequestDao, never()).resolve(anyLong(), any(), any(), any());
    }

    @Test
    void aprobarAuditaLaAprobacionYLaDenegacionAutomaticaDeLosCompaneros() throws ApplicationException {
        AbsenceRequestDto deCarlos = guardada(7L, CARLOS_ID, AbsenceStatus.PENDING);
        AbsenceRequestDto deMarta = guardada(8L, MARTA_ID, AbsenceStatus.PENDING);
        when(absenceRequestDao.findById(7L)).thenReturn(Optional.of(deCarlos));
        stubEmpleado(empleado(CARLOS_ID, TEAM_ID));
        stubEmpleado(empleado(MARTA_ID, TEAM_ID));
        when(employeeDao.findActiveTeammateIds(TEAM_ID, CARLOS_ID)).thenReturn(List.of(MARTA_ID));
        when(absenceRequestDao.findOverlapping(List.of(MARTA_ID), AbsenceStatus.APPROVED, LUNES, VIERNES))
                .thenReturn(List.of());
        when(absenceRequestDao.findOverlapping(List.of(MARTA_ID), AbsenceStatus.PENDING, LUNES, VIERNES))
                .thenReturn(List.of(deMarta));
        when(absenceRequestDao.resolve(7L, AbsenceStatus.APPROVED, "ok", ADMIN_ID)).thenReturn(true);
        when(employeeDao.findActiveTeammateIds(TEAM_ID, MARTA_ID)).thenReturn(List.of(CARLOS_ID));
        when(absenceRequestDao.findOverlapping(List.of(CARLOS_ID), AbsenceStatus.APPROVED, LUNES, VIERNES))
                .thenReturn(List.of(new AbsenceRequestDto(null, AbsenceType.VACATION, LUNES, VIERNES, 5,
                        AbsenceStatus.APPROVED, null, null, null, CARLOS_ID, 1L)));

        service.approve(7L, ADMIN_ID, "ok");

        verify(auditLog).record(AuditActor.user(ADMIN_ID), AuditAction.ABSENCE_APPROVED, 7L, AuditDetails.of(
                "requesterId", CARLOS_ID, "type", AbsenceType.VACATION, "startDate", LUNES, "endDate", VIERNES,
                "reason", "ok"));
        verify(auditLog).record(AuditActor.SYSTEM, AuditAction.ABSENCE_AUTO_REJECTED, 8L, AuditDetails.of(
                "requesterId", MARTA_ID, "startDate", LUNES, "endDate", VIERNES,
                "reason", "absencerequest.noCoverage", "approvedRequestId", 7L));
    }

    private void stubEmpleado(EmployeeDto empleado) {
        when(employeeDao.getActiveById(empleado.id())).thenReturn(Optional.of(empleado));
        when(workdayDao.getActiveBetween(List.of(empleado.id()), LUNES, VIERNES))
                .thenReturn(List.of(jornada(empleado.id(), empleado.id())));
    }

    private static AbsenceRequestDto guardada(long id, long userId, AbsenceStatus estado) {
        return new AbsenceRequestDto(id, AbsenceType.VACATION, LUNES, VIERNES, 5, estado, null, null, null, userId,
                null);
    }

    private static WorkdayDto jornada(long id, long userId) {
        return new WorkdayDto(id, WorkdayType.FULL_TIME, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                LocalTime.of(8, 0), LUNES_A_VIERNES, userId);
    }

    private static EmployeeDto empleado(long id, Long teamId) {
        return new EmployeeDto(id, "11111111H", "Carlos", "Martínez Ruiz", "carlos@example.com", null, teamId);
    }
}
