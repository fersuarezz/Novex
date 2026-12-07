package giis.ips.service.employee;

import giis.ips.service.audit.AuditLog;
import giis.ips.config.ClubHours;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.DuplicateEmailException;
import giis.ips.domain.exception.DuplicateNifException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.exception.WorkdayOverwriteException;
import giis.ips.domain.model.audit.AuditAction;
import giis.ips.domain.model.audit.AuditActor;
import giis.ips.domain.model.audit.AuditDetails;
import giis.ips.domain.model.employee.EmployeeDto;
import giis.ips.domain.model.employee.NewEmployeeDto;
import giis.ips.domain.model.employee.UpdateEmployeeDto;
import giis.ips.domain.model.user.NewUserDto;
import giis.ips.domain.model.user.UpdateUserDto;
import giis.ips.domain.model.workday.WorkdayDto;
import giis.ips.domain.model.workday.WorkdayType;
import giis.ips.service.team.TeamService;
import giis.ips.service.ticket.TicketService;
import giis.ips.service.user.UserDao;
import giis.ips.service.workday.WorkdayDao;
import giis.ips.service.workday.WorkdayService;
import giis.ips.service.workday.WorkdayValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import giis.ips.security.PasswordGenerator;
import giis.ips.security.PasswordHasher;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceImplTest {

    private static final Set<DayOfWeek> LUNES_A_VIERNES = Set.of(
            DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY);

    private static final Set<DayOfWeek> MARTES_A_SABADO = Set.of(
            DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY);

    private static final LocalDate INICIO_CONTRATO = LocalDate.now().plusDays(30);

    private static final LocalDate FIN_CONTRATO = INICIO_CONTRATO.plusYears(2);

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

    private final PasswordHasher passwordHasher = new PasswordHasher();

    private EmployeeServiceImpl service;

    @BeforeEach
    void setUp() {
        ClubHours club = new ClubHours(LocalTime.of(8, 0), LocalTime.of(22, 0));
        service = new EmployeeServiceImpl(userDao, employeeDao, workdayDao, new WorkdayValidator(club), workdayService, teamService, ticketService, auditLog, passwordHasher, new PasswordGenerator());
    }

    @Test
    void altaValidaCreaUsuarioYJornadaConElMismoId() throws ApplicationException {
        when(userDao.create(any(NewUserDto.class))).thenReturn(7L);

        long id = service.createEmployee(empleadoValido());

        assertEquals(7L, id);
        ArgumentCaptor<WorkdayDto> captor = ArgumentCaptor.forClass(WorkdayDto.class);
        verify(workdayDao).create(captor.capture());
        WorkdayDto jornada = captor.getValue();
        assertEquals(7L, jornada.userId());
        assertEquals(WorkdayType.FULL_TIME, jornada.type());
        assertEquals(LocalTime.of(8, 0), jornada.startHour());
        assertEquals(LUNES_A_VIERNES, jornada.activeDays());
    }

    @Test
    void usuarioSeCreaActivoYConFilaDeEmpleado() throws ApplicationException {
        when(userDao.create(any(NewUserDto.class))).thenReturn(7L);

        service.createEmployee(empleadoValido());

        ArgumentCaptor<NewUserDto> captor = ArgumentCaptor.forClass(NewUserDto.class);
        verify(userDao).create(captor.capture());
        assertTrue(captor.getValue().active());
        verify(employeeDao).insert(7L, false);
    }

    @Test
    void elEntrenadorSeCreaMarcadoComoEntrenador() throws ApplicationException {
        when(userDao.create(any(NewUserDto.class))).thenReturn(7L);
        NewEmployeeDto base = empleadoValido();
        NewEmployeeDto entrenador = new NewEmployeeDto(base.nif(), base.name(), base.surname(), base.email(),
                base.startTime(), base.activeDays(), base.contractStartDate(), base.contractEndDate(),
                base.workdayType(), true, null);

        service.createEmployee(entrenador);

        verify(employeeDao).insert(7L, true);
    }

    @Test
    void martesASabadoEsUnaJornadaValida() throws ApplicationException {
        when(userDao.create(any(NewUserDto.class))).thenReturn(7L);
        NewEmployeeDto dto = conCambios(empleadoValido(), MARTES_A_SABADO, LocalTime.of(8, 0), WorkdayType.FULL_TIME, FIN_CONTRATO);

        assertEquals(7L, service.createEmployee(dto));
    }

    @Test
    void diasQueNoSonLunesAViernesNiMartesASabadoSonInvalidos() {
        Set<DayOfWeek> lunesASabado = Set.of(
                DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY);
        NewEmployeeDto dto = conCambios(empleadoValido(), lunesASabado, LocalTime.of(8, 0), WorkdayType.FULL_TIME, FIN_CONTRATO);

        assertErrorSinInteracciones("workday.invalidActiveDaysPeriod", dto);
    }

    @Test
    void conContrasenaSeGuardaHasheadaParaQuePuedaEntrar() throws ApplicationException {
        when(userDao.create(any(NewUserDto.class))).thenReturn(7L);
        NewEmployeeDto base = empleadoValido();
        NewEmployeeDto conContrasena = new NewEmployeeDto(base.nif(), base.name(), base.surname(), base.email(),
                base.startTime(), base.activeDays(), base.contractStartDate(), base.contractEndDate(),
                base.workdayType(), false, "contrasena-larga");

        service.createEmployee(conContrasena);

        ArgumentCaptor<String> hash = ArgumentCaptor.forClass(String.class);
        verify(userDao).setPassword(eq(7L), hash.capture());
        assertTrue(passwordHasher.matches("contrasena-larga", hash.getValue()));
    }

    @Test
    void sinContrasenaNoSeGuardaNingunaYNoPuedeEntrar() throws ApplicationException {
        when(userDao.create(any(NewUserDto.class))).thenReturn(7L);

        service.createEmployee(empleadoValido());

        verify(userDao, never()).setPassword(anyLong(), any());
    }

    @Test
    void unaContrasenaDeMenosDeOchoCaracteresEsInvalida() {
        NewEmployeeDto base = empleadoValido();
        NewEmployeeDto corta = new NewEmployeeDto(base.nif(), base.name(), base.surname(), base.email(),
                base.startTime(), base.activeDays(), base.contractStartDate(), base.contractEndDate(),
                base.workdayType(), false, "corta");

        assertErrorSinInteracciones("employee.passwordTooShort", corta);
    }

    @Test
    void nifConFormatoInvalidoEsInvalido() {
        NewEmployeeDto dto = new NewEmployeeDto(
                "1234", "Ana", "López", "ana@example.com",
                LocalTime.of(8, 0), LUNES_A_VIERNES, INICIO_CONTRATO, FIN_CONTRATO, WorkdayType.FULL_TIME, false, null);

        assertErrorSinInteracciones("employee.invalidNif", dto);
    }

    @Test
    void horaDeEntradaConMinutosEsInvalida() {
        NewEmployeeDto dto = conCambios(empleadoValido(), LUNES_A_VIERNES, LocalTime.of(9, 30), WorkdayType.FULL_TIME, FIN_CONTRATO);

        assertErrorSinInteracciones("workday.invalidStartTimeMinutes", dto);
    }

    @Test
    void entradaAntesDeAperturaEsInvalida() {
        NewEmployeeDto dto = conCambios(empleadoValido(), LUNES_A_VIERNES, LocalTime.of(7, 0), WorkdayType.FULL_TIME, FIN_CONTRATO);

        assertErrorSinInteracciones("workday.invalidStartTime", dto);
    }

    @Test
    void salidaDespuesDeCierreEsInvalida() {
        NewEmployeeDto dto = conCambios(empleadoValido(), LUNES_A_VIERNES, LocalTime.of(15, 0), WorkdayType.FULL_TIME, FIN_CONTRATO);

        assertErrorSinInteracciones("workday.invalidEndTime", dto);
    }

    @Test
    void jornadaQueCruzaMedianocheEsInvalida() {
        NewEmployeeDto dto = conCambios(empleadoValido(), LUNES_A_VIERNES, LocalTime.of(20, 0), WorkdayType.FULL_TIME, FIN_CONTRATO);

        assertErrorSinInteracciones("workday.invalidEndTime", dto);
    }

    @Test
    void fechaDeInicioPasadaEsValida() throws ApplicationException {
        when(userDao.create(any(NewUserDto.class))).thenReturn(7L);
        NewEmployeeDto dto = new NewEmployeeDto(
                "12345678Z", "Ana", "López", "ana@example.com", LocalTime.of(8, 0), LUNES_A_VIERNES,
                LocalDate.now().minusMonths(6), FIN_CONTRATO, WorkdayType.FULL_TIME, false, null);

        assertEquals(7L, service.createEmployee(dto));
    }

    @Test
    void fechaDeInicioFuturaEsValida() throws ApplicationException {
        when(userDao.create(any(NewUserDto.class))).thenReturn(7L);
        NewEmployeeDto dto = new NewEmployeeDto(
                "12345678Z", "Ana", "López", "ana@example.com", LocalTime.of(8, 0), LUNES_A_VIERNES,
                LocalDate.now().plusMonths(6), FIN_CONTRATO.plusMonths(6), WorkdayType.FULL_TIME, false, null);

        assertEquals(7L, service.createEmployee(dto));
    }

    @Test
    void finDeContratoAnteriorAlInicioEsInvalido() {
        NewEmployeeDto dto = conCambios(empleadoValido(), LUNES_A_VIERNES, LocalTime.of(8, 0), WorkdayType.FULL_TIME,
                INICIO_CONTRATO.minusDays(1));

        assertErrorSinInteracciones("workday.invalidContractEndDate", dto);
    }

    @Test
    void nifRepetidoNoInsertaNada() {
        when(userDao.existsByNif("12345678Z")).thenReturn(true);

        assertErrorSinInteracciones("employee.duplicateNif", empleadoValido());
        verify(userDao).existsByNif("12345678Z");
    }

    @Test
    void emailRepetidoNoInsertaNada() {
        when(userDao.existsByEmail("ana@example.com")).thenReturn(true);

        assertErrorSinInteracciones("employee.duplicateEmail", empleadoValido());
    }

    private WorkdayDto contrato(long id, long userId, LocalDate inicio, LocalDate fin) {
        return new WorkdayDto(id, WorkdayType.FULL_TIME, inicio, fin, LocalTime.of(8, 0), LUNES_A_VIERNES, userId);
    }

    private final LocalDate hoy = LocalDate.now();

    @Test
    void listaLosEmpleadosActivosConSuJornadaVigente() {
        WorkdayDto jornadaDeAna = contrato(1L, 1L, hoy.minusDays(10), hoy.plusDays(10));
        when(employeeDao.getAllActive()).thenReturn(List.of(
                new EmployeeDto(1L, "12345678Z", "Ana", "López", "ana@example.com", null, null),
                new EmployeeDto(2L, "11111111H", "Luis", "Pérez", "luis@example.com", null, null)));
        when(workdayDao.getAllByUsers(List.of(1L, 2L))).thenReturn(List.of(jornadaDeAna));

        List<EmployeeDto> empleados = service.getAllActiveEmployees();

        assertEquals(2, empleados.size());
        assertEquals(jornadaDeAna, empleados.get(0).currentWorkday());
        assertNull(empleados.get(1).currentWorkday());
    }

    @Test
    void listaTodasLasJornadasDeCadaEmpleadoAgrupadasPorEmpleado() {
        WorkdayDto pasadaDeAna = contrato(1L, 1L, hoy.minusDays(100), hoy.minusDays(50));
        WorkdayDto vigenteDeAna = contrato(2L, 1L, hoy.minusDays(10), hoy.plusDays(10));
        WorkdayDto futuraDeAna = contrato(3L, 1L, hoy.plusDays(11), hoy.plusDays(100));
        WorkdayDto futuraDeLuis = contrato(4L, 2L, hoy.plusDays(5), hoy.plusDays(50));
        when(employeeDao.getAllActive()).thenReturn(List.of(
                new EmployeeDto(1L, "12345678Z", "Ana", "López", "ana@example.com", null, null),
                new EmployeeDto(2L, "11111111H", "Luis", "Pérez", "luis@example.com", null, null)));
        when(workdayDao.getAllByUsers(List.of(1L, 2L)))
                .thenReturn(List.of(pasadaDeAna, vigenteDeAna, futuraDeAna, futuraDeLuis));

        List<EmployeeDto> empleados = service.getAllActiveEmployees();

        assertEquals(List.of(pasadaDeAna, vigenteDeAna, futuraDeAna), empleados.get(0).allWorkdays());
        assertEquals(vigenteDeAna, empleados.get(0).currentWorkday());
        assertEquals(List.of(futuraDeLuis), empleados.get(1).allWorkdays());
        assertNull(empleados.get(1).currentWorkday());
    }

    @Test
    void unEmpleadoSinJornadasTieneListaVaciaYJornadaVigenteNula() {
        when(employeeDao.getAllActive()).thenReturn(List.of(
                new EmployeeDto(1L, "12345678Z", "Ana", "López", "ana@example.com", null, null)));
        when(workdayDao.getAllByUsers(List.of(1L))).thenReturn(List.of());

        EmployeeDto ana = service.getAllActiveEmployees().get(0);

        assertTrue(ana.allWorkdays().isEmpty());
        assertNull(ana.currentWorkday());
    }

    @Test
    void sinEmpleadosDevuelveListaVacia() {
        when(employeeDao.getAllActive()).thenReturn(List.of());

        assertTrue(service.getAllActiveEmployees().isEmpty());
    }

    @Test
    void obtenerUnEmpleadoDevuelveSusDatosConLaJornadaVigente() throws NotFoundException {
        WorkdayDto jornada = contrato(1L, 7L, hoy.minusDays(10), hoy.plusDays(10));
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoSinJornada()));
        when(workdayDao.getAllByUsers(List.of(7L))).thenReturn(List.of(jornada));

        EmployeeDto empleado = service.getEmployee(7L);

        assertEquals("12345678Z", empleado.nif());
        assertEquals(jornada, empleado.currentWorkday());
        assertEquals(List.of(jornada), empleado.allWorkdays());
    }

    @Test
    void obtenerUnEmpleadoDevuelveTodasSusJornadasYLaVigenteEntreEllas() throws NotFoundException {
        WorkdayDto pasada = contrato(1L, 7L, hoy.minusDays(100), hoy.minusDays(50));
        WorkdayDto vigente = contrato(2L, 7L, hoy.minusDays(10), hoy.plusDays(10));
        WorkdayDto futura = contrato(3L, 7L, hoy.plusDays(11), hoy.plusDays(100));
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoSinJornada()));
        when(workdayDao.getAllByUsers(List.of(7L))).thenReturn(List.of(pasada, vigente, futura));

        EmployeeDto empleado = service.getEmployee(7L);

        assertEquals(List.of(pasada, vigente, futura), empleado.allWorkdays());
        assertEquals(vigente, empleado.currentWorkday());
    }

    @Test
    void obtenerUnEmpleadoSoloConJornadaFuturaNoTieneJornadaVigente() throws NotFoundException {
        WorkdayDto futura = contrato(3L, 7L, hoy.plusDays(11), hoy.plusDays(100));
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoSinJornada()));
        when(workdayDao.getAllByUsers(List.of(7L))).thenReturn(List.of(futura));

        EmployeeDto empleado = service.getEmployee(7L);

        assertNull(empleado.currentWorkday());
        assertEquals(List.of(futura), empleado.allWorkdays());
    }

    @Test
    void obtenerUnEmpleadoSinJornadasDevuelveJornadaNulaYListaVacia() throws NotFoundException {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoSinJornada()));
        when(workdayDao.getAllByUsers(List.of(7L))).thenReturn(List.of());

        EmployeeDto empleado = service.getEmployee(7L);

        assertNull(empleado.currentWorkday());
        assertTrue(empleado.allWorkdays().isEmpty());
    }

    @Test
    void obtenerUnEmpleadoInexistenteONoActivoNoSeEncuentra() {
        when(employeeDao.getActiveById(99L)).thenReturn(Optional.empty());

        NotFoundException error = assertThrows(NotFoundException.class, () -> service.getEmployee(99L));

        assertEquals("employee.notFound", error.getKey());
        verifyNoInteractions(workdayDao);
    }

    @Test
    void restablecerLaContrasenaGeneraUnaNuevaYGuardaSoloSuHash() throws ApplicationException {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoSinJornada()));

        String password = service.resetPassword(7L);

        assertEquals(PasswordGenerator.LENGTH, password.length());
        ArgumentCaptor<String> hash = ArgumentCaptor.forClass(String.class);
        verify(userDao).setPassword(eq(7L), hash.capture());
        assertTrue(passwordHasher.matches(password, hash.getValue()));
    }

    @Test
    void restablecerLaContrasenaQuedaEnLaAuditoriaSinLaContrasena() throws ApplicationException {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoSinJornada()));

        service.resetPassword(7L);

        ArgumentCaptor<AuditDetails> details = ArgumentCaptor.forClass(AuditDetails.class);
        verify(auditLog).record(eq(AuditActor.CURRENT_USER), eq(AuditAction.EMPLOYEE_PASSWORD_RESET), eq(7L),
                details.capture());
        assertFalse(details.getValue().toString().contains("password"));
    }

    @Test
    void noSePuedeRestablecerLaContrasenaDeUnEmpleadoQueNoExiste() {
        when(employeeDao.getActiveById(99L)).thenReturn(Optional.empty());

        NotFoundException error = assertThrows(NotFoundException.class, () -> service.resetPassword(99L));

        assertEquals("employee.notFound", error.getKey());
        verify(userDao, never()).setPassword(anyLong(), any());
        verifyNoInteractions(auditLog);
    }

    @Test
    void desactivarUnEmpleadoExistenteLoDesactiva() throws ApplicationException {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoSinJornada()));

        service.deactivateEmployee(7L);

        verify(userDao).deactivate(7L);
    }

    @Test
    void desactivarUnEmpleadoNoTocaSusJornadas() throws ApplicationException {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoSinJornada()));

        service.deactivateEmployee(7L);

        verifyNoInteractions(workdayDao);
    }

    @Test
    void desactivarUnEmpleadoDeUnEquipoCompruebaLaCoberturaSinEl() throws ApplicationException {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoEnEquipo()));

        service.deactivateEmployee(7L);

        verify(teamService).checkCoverageWithout(3L, 7L);
        verify(userDao).deactivate(7L);
    }

    @Test
    void desactivarUnEmpleadoSinEquipoNoCompruebaLaCobertura() throws ApplicationException {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoSinJornada()));

        service.deactivateEmployee(7L);

        verifyNoInteractions(teamService);
    }

    @Test
    void siElEquipoDejariaDeEstarCubiertoNoSeDesactiva() throws ValidationException {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoEnEquipo()));
        doThrow(new ValidationException("team.notCoveredOn", INICIO_CONTRATO))
                .when(teamService).checkCoverageWithout(3L, 7L);

        ApplicationException error = assertThrows(ValidationException.class, () -> service.deactivateEmployee(7L));

        assertEquals("team.notCoveredOn", error.getKey());
        verify(userDao, never()).deactivate(any(Long.class));
    }

    @Test
    void desactivarReasignaSusIncidenciasDespuesDeDesactivarlo() throws ApplicationException {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoEnEquipo()));

        service.deactivateEmployee(7L);

        InOrder orden = inOrder(userDao, ticketService);
        orden.verify(userDao).deactivate(7L);
        orden.verify(ticketService).reassignOpenTicketsOf(7L);
    }

    @Test
    void siElEquipoDejariaDeEstarCubiertoNoSeReasignanLasIncidencias() throws ValidationException {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoEnEquipo()));
        doThrow(new ValidationException("team.notCoveredOn", INICIO_CONTRATO))
                .when(teamService).checkCoverageWithout(3L, 7L);

        assertThrows(ValidationException.class, () -> service.deactivateEmployee(7L));

        verifyNoInteractions(ticketService);
    }

    @Test
    void siNoSePuedenReasignarLasIncidenciasSePropagaElError() throws ValidationException {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoEnEquipo()));
        doThrow(new ValidationException("ticket.noAvailableEmployee"))
                .when(ticketService).reassignOpenTicketsOf(7L);

        ApplicationException error = assertThrows(ValidationException.class, () -> service.deactivateEmployee(7L));

        assertEquals("ticket.noAvailableEmployee", error.getKey());
    }

    @Test
    void desactivarUnEmpleadoInexistenteONoActivoNoSeEncuentra() {
        when(employeeDao.getActiveById(99L)).thenReturn(Optional.empty());

        NotFoundException error = assertThrows(NotFoundException.class, () -> service.deactivateEmployee(99L));

        assertEquals("employee.notFound", error.getKey());
        verify(userDao, never()).deactivate(any(Long.class));
    }

    @Test
    void actualizarGuardaNifNombreApellidosYEmail() throws ApplicationException {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoSinJornada()));

        service.update(7L, edicion("Marta", "Pérez", "marta@example.com"));

        verify(userDao).update(7L, new UpdateUserDto("12345678Z", "Marta", "Pérez", "marta@example.com"));
    }

    @Test
    void actualizarPuedeCambiarElNif() throws ApplicationException {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoSinJornada()));
        when(userDao.existsByNif("87654321X")).thenReturn(false);

        service.update(7L, edicionConNif("87654321X", "Ana", "López", "ana@example.com"));

        verify(userDao).update(7L, new UpdateUserDto("87654321X", "Ana", "López", "ana@example.com"));
    }

    @Test
    void actualizarConUnNifDeFormatoInvalidoEsInvalidoSinConsultarNiEscribir() {
        ValidationException error = assertThrows(ValidationException.class,
                () -> service.update(7L, edicionConNif("123", "Ana", "López", "ana@example.com")));

        assertEquals("employee.invalidNif", error.getKey());
        verifyNoInteractions(userDao, workdayService);
    }

    @Test
    void actualizarConElNifDeOtroUsuarioEsInvalido() {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoSinJornada()));
        when(userDao.existsByNif("87654321X")).thenReturn(true);

        ApplicationException error = assertThrows(ApplicationException.class,
                () -> service.update(7L, edicionConNif("87654321X", "Ana", "López", "ana@example.com")));

        assertEquals("employee.duplicateNif", error.getKey());
        verify(userDao, never()).update(anyLong(), any(UpdateUserDto.class));
        verifyNoInteractions(workdayService);
    }

    @Test
    void actualizarSinCambiarElNifNoLoComparaConLaBaseDeDatos() throws ApplicationException {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoSinJornada()));

        service.update(7L, edicion("Marta", "Pérez", "ana@example.com"));

        verify(userDao, never()).existsByNif(any());
    }

    @Test
    void actualizarUnEmpleadoInexistenteONoActivoNoSeEncuentra() {
        when(employeeDao.getActiveById(99L)).thenReturn(Optional.empty());

        NotFoundException error = assertThrows(NotFoundException.class,
                () -> service.update(99L, edicion("Marta", "Pérez", "marta@example.com")));

        assertEquals("employee.notFound", error.getKey());
        verify(userDao, never()).update(anyLong(), any(UpdateUserDto.class));
        verifyNoInteractions(workdayService);
    }

    @Test
    void actualizarConElEmailDeOtroUsuarioEsInvalido() {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoSinJornada()));
        when(userDao.existsByEmail("luis@example.com")).thenReturn(true);

        ApplicationException error = assertThrows(ApplicationException.class,
                () -> service.update(7L, edicion("Ana", "López", "luis@example.com")));

        assertEquals("employee.duplicateEmail", error.getKey());
        verify(userDao, never()).update(anyLong(), any(UpdateUserDto.class));
        verifyNoInteractions(workdayService);
    }

    @Test
    void actualizarSinCambiarElEmailNoLoComparaConLaBaseDeDatos() throws ApplicationException {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoSinJornada()));

        service.update(7L, edicion("Marta", "Pérez", "ana@example.com"));

        verify(userDao, never()).existsByEmail(any());
        verify(userDao).update(7L, new UpdateUserDto("12345678Z", "Marta", "Pérez", "ana@example.com"));
    }

    @Test
    void cambiarSoloLasMayusculasDelEmailNoEsUnDuplicado() throws ApplicationException {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoSinJornada()));

        service.update(7L, edicion("Ana", "López", "ANA@example.com"));

        verify(userDao, never()).existsByEmail(any());
        verify(userDao).update(7L, new UpdateUserDto("12345678Z", "Ana", "López", "ANA@example.com"));
    }

    @Test
    void siElDaoDetectaElEmailDuplicadoSeConvierteEnErrorDeValidacion() {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoSinJornada()));
        doThrow(new DuplicateEmailException(null))
                .when(userDao).update(eq(7L), any(UpdateUserDto.class));

        ApplicationException error = assertThrows(ValidationException.class,
                () -> service.update(7L, edicion("Ana", "López", "otro@example.com")));

        assertEquals("employee.duplicateEmail", error.getKey());
    }

    @Test
    void siElDaoDetectaElNifDuplicadoSeConvierteEnErrorDeValidacionDelNif() {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoSinJornada()));
        doThrow(new DuplicateNifException(null))
                .when(userDao).update(eq(7L), any(UpdateUserDto.class));

        ApplicationException error = assertThrows(ValidationException.class,
                () -> service.update(7L, edicionConNif("87654321X", "Ana", "López", "ana@example.com")));

        assertEquals("employee.duplicateNif", error.getKey());
    }

    @Test
    void siElDaoDetectaUnNifDuplicadoAlCrearNoSeCreaLaJornada() {
        when(userDao.create(any(NewUserDto.class))).thenThrow(new DuplicateNifException(null));

        ApplicationException error = assertThrows(ValidationException.class,
                () -> service.createEmployee(empleadoValido()));

        assertEquals("employee.duplicateNif", error.getKey());
        verifyNoInteractions(workdayDao);
    }

    @Test
    void siElDaoDetectaUnEmailDuplicadoAlCrearNoSeCreaLaJornada() {
        when(userDao.create(any(NewUserDto.class))).thenThrow(new DuplicateEmailException(null));

        ApplicationException error = assertThrows(ValidationException.class,
                () -> service.createEmployee(empleadoValido()));

        assertEquals("employee.duplicateEmail", error.getKey());
        verifyNoInteractions(workdayDao);
    }

    @Test
    void actualizarGuardaLaJornadaDelEmpleadoATravesDelServicioDeJornadas() throws ApplicationException {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoSinJornada()));
        UpdateEmployeeDto edicion = edicion("Ana", "López", "ana@example.com");

        service.update(7L, edicion);

        verify(workdayService).save(7L, edicion.toWorkday(), false);
    }

    @Test
    void actualizarPasaAlServicioDeJornadasLaConfirmacionDelAdministrador() throws ApplicationException {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoSinJornada()));
        UpdateEmployeeDto edicion = new UpdateEmployeeDto("12345678Z", "Ana", "López", "ana@example.com",
                LocalTime.of(8, 0), LUNES_A_VIERNES, INICIO_CONTRATO, FIN_CONTRATO, WorkdayType.FULL_TIME, true);

        service.update(7L, edicion);

        verify(workdayService).save(7L, edicion.toWorkday(), true);
    }

    @Test
    void siHayQueConfirmarLaSobrescrituraNoSeActualizaElUsuario() throws ApplicationException {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoSinJornada()));
        doThrow(new WorkdayOverwriteException(jornadaConId(50L, INICIO_CONTRATO, FIN_CONTRATO),
                edicion("Ana", "López", "ana@example.com").toWorkday()))
                .when(workdayService).save(eq(7L), any(WorkdayDto.class), anyBoolean());

        ApplicationException error = assertThrows(WorkdayOverwriteException.class,
                () -> service.update(7L, edicion("Marta", "Pérez", "marta@example.com")));

        assertEquals("workday.overwriteRequiresConfirmation", error.getKey());
        verify(userDao, never()).update(anyLong(), any(UpdateUserDto.class));
    }

    @Test
    void siLaJornadaNoSePuedeGuardarNoSeActualizaElUsuario() throws ApplicationException {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoSinJornada()));
        doThrow(new ValidationException("workday.overlappingWorkdays"))
                .when(workdayService).save(eq(7L), any(WorkdayDto.class), anyBoolean());

        ApplicationException error = assertThrows(ApplicationException.class,
                () -> service.update(7L, edicion("Marta", "Pérez", "marta@example.com")));

        assertEquals("workday.overlappingWorkdays", error.getKey());
        verify(userDao, never()).update(anyLong(), any(UpdateUserDto.class));
    }

    @Test
    void actualizarLaJornadaDeUnMiembroDeEquipoCompruebaLaCobertura() throws ApplicationException {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoEnEquipo()));
        UpdateEmployeeDto edicion = edicion("Ana", "López", "ana@example.com");
        when(workdayService.isChange(7L, edicion.toWorkday())).thenReturn(true);

        service.update(7L, edicion);

        verify(teamService).checkCoverageReplacing(3L, 7L, edicion.toWorkday());
        verify(workdayService).save(7L, edicion.toWorkday(), false);
    }

    @Test
    void actualizarSinCambiarLaJornadaNoCompruebaLaCoberturaDelEquipo() throws ApplicationException {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoEnEquipo()));
        UpdateEmployeeDto edicion = edicion("Marta", "Pérez", "ana@example.com");
        when(workdayService.isChange(7L, edicion.toWorkday())).thenReturn(false);

        service.update(7L, edicion);

        verifyNoInteractions(teamService);
        verify(userDao).update(7L, new UpdateUserDto("12345678Z", "Marta", "Pérez", "ana@example.com"));
    }

    @Test
    void actualizarUnEmpleadoSinEquipoNoCompruebaLaCobertura() throws ApplicationException {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoSinJornada()));

        service.update(7L, edicion("Ana", "López", "ana@example.com"));

        verifyNoInteractions(teamService);
    }

    @Test
    void siElEquipoDejariaDeEstarCubiertoNoSeGuardaNada() throws ValidationException {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoEnEquipo()));
        UpdateEmployeeDto edicion = edicion("Ana", "López", "ana@example.com");
        when(workdayService.isChange(7L, edicion.toWorkday())).thenReturn(true);
        doThrow(new ValidationException("team.notCoveredOn", INICIO_CONTRATO))
                .when(teamService).checkCoverageReplacing(3L, 7L, edicion.toWorkday());

        ApplicationException error = assertThrows(ValidationException.class, () -> service.update(7L, edicion));

        assertEquals("team.notCoveredOn", error.getKey());
        verify(workdayService, never()).save(anyLong(), any(WorkdayDto.class), anyBoolean());
        verify(userDao, never()).update(anyLong(), any(UpdateUserDto.class));
    }

    @Test
    void unaJornadaInvalidaSeRechazaAntesDeComprobarLaCobertura() {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoEnEquipo()));
        UpdateEmployeeDto antesDeAbrir = new UpdateEmployeeDto("12345678Z", "Ana", "López", "ana@example.com",
                LocalTime.of(7, 0), LUNES_A_VIERNES, INICIO_CONTRATO, FIN_CONTRATO, WorkdayType.FULL_TIME, false);

        ValidationException error = assertThrows(ValidationException.class, () -> service.update(7L, antesDeAbrir));

        assertEquals("workday.invalidStartTime", error.getKey());
        verifyNoInteractions(teamService, workdayService);
    }

    @Test
    void eliminarUnaJornadaFuturaDeUnEmpleadoSinEquipoLaBorra() throws ApplicationException {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoSinJornada()));
        when(workdayDao.getAllByUsers(List.of(7L))).thenReturn(List.of(jornadaConId(50L, INICIO_CONTRATO, FIN_CONTRATO)));
        when(workdayDao.delete(50L)).thenReturn(true);

        service.deleteWorkday(7L, 50L);

        verify(workdayDao).delete(50L);
        verifyNoInteractions(teamService);
    }

    @Test
    void eliminarUnaJornadaFuturaDeUnEmpleadoDeEquipoCompruebaLaCoberturaAntesDeBorrar() throws ApplicationException {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoEnEquipo()));
        when(workdayDao.getAllByUsers(List.of(7L))).thenReturn(List.of(jornadaConId(50L, INICIO_CONTRATO, FIN_CONTRATO)));
        when(workdayDao.delete(50L)).thenReturn(true);

        service.deleteWorkday(7L, 50L);

        InOrder orden = inOrder(teamService, workdayDao);
        orden.verify(teamService).checkCoverageWithoutWorkday(3L, 7L, 50L);
        orden.verify(workdayDao).delete(50L);
    }

    @Test
    void siElEquipoDejariaDeEstarCubiertoNoSeBorraLaJornada() throws ValidationException {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoEnEquipo()));
        when(workdayDao.getAllByUsers(List.of(7L))).thenReturn(List.of(jornadaConId(50L, INICIO_CONTRATO, FIN_CONTRATO)));
        doThrow(new ValidationException("team.notCoveredOn", INICIO_CONTRATO))
                .when(teamService).checkCoverageWithoutWorkday(3L, 7L, 50L);

        ValidationException error = assertThrows(ValidationException.class, () -> service.deleteWorkday(7L, 50L));

        assertEquals("team.notCoveredOn", error.getKey());
        verify(workdayDao, never()).delete(anyLong());
    }

    @Test
    void noSePuedeEliminarUnaJornadaVigente() {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoEnEquipo()));
        when(workdayDao.getAllByUsers(List.of(7L)))
                .thenReturn(List.of(jornadaConId(50L, LocalDate.now().minusDays(10), FIN_CONTRATO)));

        ValidationException error = assertThrows(ValidationException.class, () -> service.deleteWorkday(7L, 50L));

        assertEquals("workday.onlyFutureDeletable", error.getKey());
        verifyNoInteractions(teamService);
        verify(workdayDao, never()).delete(anyLong());
    }

    @Test
    void noSePuedeEliminarUnaJornadaPasada() {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoSinJornada()));
        when(workdayDao.getAllByUsers(List.of(7L)))
                .thenReturn(List.of(jornadaConId(50L, LocalDate.now().minusYears(2), LocalDate.now().minusYears(1))));

        ValidationException error = assertThrows(ValidationException.class, () -> service.deleteWorkday(7L, 50L));

        assertEquals("workday.onlyFutureDeletable", error.getKey());
        verify(workdayDao, never()).delete(anyLong());
    }

    @Test
    void unaJornadaQueEmpiezaHoyYaNoEsFutura() {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoSinJornada()));
        when(workdayDao.getAllByUsers(List.of(7L))).thenReturn(List.of(jornadaConId(50L, LocalDate.now(), FIN_CONTRATO)));

        assertThrows(ValidationException.class, () -> service.deleteWorkday(7L, 50L));

        verify(workdayDao, never()).delete(anyLong());
    }

    @Test
    void eliminarUnaJornadaQueNoEsDelEmpleadoDaNoEncontrada() {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoSinJornada()));
        when(workdayDao.getAllByUsers(List.of(7L))).thenReturn(List.of(jornadaConId(51L, INICIO_CONTRATO, FIN_CONTRATO)));

        NotFoundException error = assertThrows(NotFoundException.class, () -> service.deleteWorkday(7L, 50L));

        assertEquals("workday.notFound", error.getKey());
        verify(workdayDao, never()).delete(anyLong());
    }

    @Test
    void siLaJornadaDesapareceAntesDeBorrarlaDaNoEncontrada() {
        when(employeeDao.getActiveById(7L)).thenReturn(Optional.of(empleadoSinJornada()));
        when(workdayDao.getAllByUsers(List.of(7L))).thenReturn(List.of(jornadaConId(50L, INICIO_CONTRATO, FIN_CONTRATO)));
        when(workdayDao.delete(50L)).thenReturn(false);

        NotFoundException error = assertThrows(NotFoundException.class, () -> service.deleteWorkday(7L, 50L));

        assertEquals("workday.notFound", error.getKey());
    }

    @Test
    void eliminarUnaJornadaDeUnEmpleadoInexistenteODesactivadoDaNoEncontrado() {
        when(employeeDao.getActiveById(99L)).thenReturn(Optional.empty());

        NotFoundException error = assertThrows(NotFoundException.class, () -> service.deleteWorkday(99L, 50L));

        assertEquals("employee.notFound", error.getKey());
        verifyNoInteractions(workdayDao, teamService);
    }

    private WorkdayDto jornadaConId(long id, LocalDate inicio, LocalDate fin) {
        return new WorkdayDto(id, WorkdayType.FULL_TIME, inicio, fin, LocalTime.of(8, 0), LUNES_A_VIERNES, 7L);
    }

    private EmployeeDto empleadoEnEquipo() {
        return new EmployeeDto(7L, "12345678Z", "Ana", "López", "ana@example.com", null, 3L);
    }

    private UpdateEmployeeDto edicion(String nombre, String apellidos, String email) {
        return edicionConNif("12345678Z", nombre, apellidos, email);
    }

    private UpdateEmployeeDto edicionConNif(String nif, String nombre, String apellidos, String email) {
        return new UpdateEmployeeDto(nif, nombre, apellidos, email,
                LocalTime.of(8, 0), LUNES_A_VIERNES, INICIO_CONTRATO, FIN_CONTRATO, WorkdayType.FULL_TIME, false);
    }

    private EmployeeDto empleadoSinJornada() {
        return new EmployeeDto(7L, "12345678Z", "Ana", "López", "ana@example.com", null, null);
    }

    private NewEmployeeDto empleadoValido() {
        return new NewEmployeeDto(
                "12345678Z", "Ana", "López", "ana@example.com",
                LocalTime.of(8, 0), LUNES_A_VIERNES, INICIO_CONTRATO, FIN_CONTRATO, WorkdayType.FULL_TIME, false, null);
    }

    private NewEmployeeDto conCambios(NewEmployeeDto base, Set<DayOfWeek> dias, LocalTime entrada,
                                      WorkdayType tipo, LocalDate fechaFin) {
        return new NewEmployeeDto(
                base.nif(), base.name(), base.surname(), base.email(),
                entrada, dias, base.contractStartDate(), fechaFin, tipo, base.instructor(), base.password());
    }

    private void assertErrorSinInteracciones(String clave, NewEmployeeDto dto) {
        ApplicationException error = assertThrows(ApplicationException.class, () -> service.createEmployee(dto));
        assertEquals(clave, error.getKey());
        verify(userDao, never()).create(any(NewUserDto.class));
        verifyNoInteractions(workdayDao);
    }
}
