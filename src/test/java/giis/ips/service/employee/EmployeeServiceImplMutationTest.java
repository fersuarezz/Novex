package giis.ips.service.employee;

import giis.ips.config.ClubHours;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.model.audit.AuditAction;
import giis.ips.domain.model.audit.AuditActor;
import giis.ips.domain.model.audit.AuditDetails;
import giis.ips.domain.model.employee.EmployeeDto;
import giis.ips.domain.model.employee.NewEmployeeDto;
import giis.ips.domain.model.employee.UpdateEmployeeDto;
import giis.ips.domain.model.user.NewUserDto;
import giis.ips.domain.model.workday.WorkdayDto;
import giis.ips.domain.model.workday.WorkdayType;
import giis.ips.security.PasswordGenerator;
import giis.ips.security.PasswordHasher;
import giis.ips.service.audit.AuditLog;
import giis.ips.service.team.TeamService;
import giis.ips.service.ticket.TicketService;
import giis.ips.service.user.UserDao;
import giis.ips.service.workday.WorkdayDao;
import giis.ips.service.workday.WorkdayService;
import giis.ips.service.workday.WorkdayValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Contenido exacto de la auditoría de {@link EmployeeServiceImpl}, para completar {@link EmployeeServiceImplTest}. */
@ExtendWith(MockitoExtension.class)
class EmployeeServiceImplMutationTest {

    private static final Set<DayOfWeek> LUNES_A_VIERNES = Set.of(
            DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY);
    private static final LocalDate INICIO = LocalDate.now().plusDays(30);
    private static final LocalDate FIN = INICIO.plusYears(2);
    private static final String JORNADA_NUEVA = "FULL_TIME " + INICIO + "/" + FIN + " 08:00 [MON, TUE, WED, THU, FRI]";

    @Mock
    private AuditLog auditLog;
    @Mock
    private UserDao userDao;
    @Mock
    private EmployeeDao employeeDao;
    @Mock
    private WorkdayDao workdayDao;
    @Mock
    private WorkdayService workdayService;
    @Mock
    private TeamService teamService;
    @Mock
    private TicketService ticketService;

    private EmployeeServiceImpl service;

    @BeforeEach
    void setUp() {
        ClubHours club = new ClubHours(LocalTime.of(8, 0), LocalTime.of(22, 0));
        service = new EmployeeServiceImpl(userDao, employeeDao, workdayDao, new WorkdayValidator(club), workdayService,
                teamService, ticketService, auditLog, new PasswordHasher(), new PasswordGenerator());
    }

    @Test
    void elAltaQuedaAuditadaConSusDatosYSiPuedeIniciarSesion() throws ApplicationException {
        when(userDao.create(any(NewUserDto.class))).thenReturn(7L, 8L);

        // Contraseña de justo ocho caracteres: válida, y con ella puede entrar
        service.createEmployee(nuevo("12345678Z", "12345678"));
        service.createEmployee(nuevo("87654321X", null));

        verify(auditLog).record(AuditActor.CURRENT_USER, AuditAction.EMPLOYEE_CREATED, 7L, AuditDetails.of(
                "name", "Ana López", "nif", "12345678Z", "email", "ana@example.com", "instructor", false,
                "canSignIn", true).with("workday", JORNADA_NUEVA));
        verify(auditLog).record(AuditActor.CURRENT_USER, AuditAction.EMPLOYEE_CREATED, 8L, AuditDetails.of(
                "name", "Ana López", "nif", "87654321X", "email", "ana@example.com", "instructor", false,
                "canSignIn", false).with("workday", JORNADA_NUEVA));
    }

    @Test
    void desactivarYBorrarUnaJornadaQuedanAuditados() throws ApplicationException {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleado("12345678Z", "Ana", "López", "ana@example.com", 3L)));
        WorkdayDto futura = new WorkdayDto(50L, WorkdayType.FULL_TIME, INICIO, FIN, LocalTime.of(8, 0), LUNES_A_VIERNES, 7L);
        when(workdayDao.getAllByUsers(List.of(7L))).thenReturn(List.of(futura));
        when(workdayDao.delete(50L)).thenReturn(true);

        service.deactivateEmployee(7L);
        service.deleteWorkday(7L, 50L);

        verify(auditLog).record(AuditActor.CURRENT_USER, AuditAction.EMPLOYEE_DEACTIVATED, 7L,
                AuditDetails.of("name", "Ana López", "teamId", 3L));
        verify(auditLog).record(AuditActor.CURRENT_USER, AuditAction.WORKDAY_DELETED, 50L, AuditDetails.of(
                "employee", "Ana López", "employeeId", 7L, "workday", JORNADA_NUEVA));
    }

    @Test
    void actualizarAuditaCadaCampoCambiadoConSuValorAnteriorYElNuevo() throws ApplicationException {
        WorkdayDto actual = new WorkdayDto(1L, WorkdayType.PART_TIME, LocalDate.of(2024, 1, 1), LocalDate.of(2024, 12, 31),
                LocalTime.of(9, 0), Set.of(DayOfWeek.SATURDAY, DayOfWeek.TUESDAY), 7L);
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(
                new EmployeeDto(7L, "12345678Z", "Ana", "López", "ana@example.com", actual, null)));
        when(workdayService.isChange(7L, nuevaJornada())).thenReturn(true);

        // Solo cambia el apellido (no el nombre), además del NIF, el email y la jornada
        service.update(7L, edicion("87654321X", "Ana", "Pérez", "otra@example.com"));

        verify(auditLog).record(AuditActor.CURRENT_USER, AuditAction.EMPLOYEE_UPDATED, 7L, AuditDetails.of("name", "Ana López")
                .with("previousNif", "12345678Z").with("nif", "87654321X")
                .with("newName", "Ana Pérez")
                .with("previousEmail", "ana@example.com").with("email", "otra@example.com")
                .with("previousWorkday", "PART_TIME 2024-01-01/2024-12-31 09:00 [TUE, SAT]")
                .with("workday", JORNADA_NUEVA)
                .with("changedFields", List.of("nif", "name", "email", "workday")));
    }

    @Test
    void actualizarSoloAuditaLoQueCambiaDeVerdad() throws ApplicationException {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleado("12345678Z", "Ana", "López", "ana@example.com", null)));
        when(workdayService.isChange(7L, nuevaJornada())).thenReturn(false);

        // Mismo NIF y apellidos, el email solo cambia de mayúsculas y la jornada es la misma
        service.update(7L, edicion("12345678Z", "Ana", "López", "ANA@example.com"));
        // Solo cambia el nombre (no el apellido)
        service.update(7L, edicion("12345678Z", "Marta", "López", "ana@example.com"));

        verify(auditLog).record(AuditActor.CURRENT_USER, AuditAction.EMPLOYEE_UPDATED, 7L,
                AuditDetails.of("name", "Ana López").with("changedFields", List.of()));
        verify(auditLog).record(AuditActor.CURRENT_USER, AuditAction.EMPLOYEE_UPDATED, 7L,
                AuditDetails.of("name", "Ana López").with("newName", "Marta López").with("changedFields", List.of("name")));
    }

    private static NewEmployeeDto nuevo(String nif, String password) {
        return new NewEmployeeDto(nif, "Ana", "López", "ana@example.com", LocalTime.of(8, 0), LUNES_A_VIERNES, INICIO, FIN,
                WorkdayType.FULL_TIME, false, password);
    }

    private static EmployeeDto empleado(String nif, String nombre, String apellidos, String email, Long equipo) {
        return new EmployeeDto(7L, nif, nombre, apellidos, email, null, equipo);
    }

    private static UpdateEmployeeDto edicion(String nif, String nombre, String apellidos, String email) {
        return new UpdateEmployeeDto(nif, nombre, apellidos, email, LocalTime.of(8, 0), LUNES_A_VIERNES, INICIO, FIN,
                WorkdayType.FULL_TIME, false);
    }

    private static WorkdayDto nuevaJornada() {
        return edicion("x", "x", "x", "x").toWorkday();
    }
}
