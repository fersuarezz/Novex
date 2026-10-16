package giis.ips.service.employee;

import giis.ips.config.ClubHours;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.employee.EmployeeDto;
import giis.ips.domain.model.employee.NewEmployeeDto;
import giis.ips.domain.model.user.NewUserDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.domain.model.workday.WorkdayDto;
import giis.ips.domain.model.workday.WorkdayType;
import giis.ips.service.user.UserDao;
import giis.ips.service.workday.WorkdayDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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
    private UserDao userDao;

    @Mock
    private WorkdayDao workdayDao;

    private EmployeeServiceImpl service;

    @BeforeEach
    void setUp() {
        ClubHours club = new ClubHours(LocalTime.of(8, 0), LocalTime.of(22, 0));
        service = new EmployeeServiceImpl(userDao, club, workdayDao);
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
    void usuarioSeCreaComoEmpleadoActivo() throws ApplicationException {
        when(userDao.create(any(NewUserDto.class))).thenReturn(7L);

        service.createEmployee(empleadoValido());

        ArgumentCaptor<NewUserDto> captor = ArgumentCaptor.forClass(NewUserDto.class);
        verify(userDao).create(captor.capture());
        assertEquals(Role.EMPLOYEE, captor.getValue().role());
        assertTrue(captor.getValue().active());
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

        assertErrorSinInteracciones("employee.invalidActiveDaysPeriod", dto);
    }

    @Test
    void nifConFormatoInvalidoEsInvalido() {
        NewEmployeeDto dto = new NewEmployeeDto(
                "1234", "Ana", "López", "ana@example.com",
                LocalTime.of(8, 0), LUNES_A_VIERNES, INICIO_CONTRATO, FIN_CONTRATO, WorkdayType.FULL_TIME);

        assertErrorSinInteracciones("employee.invalidNif", dto);
    }

    @Test
    void horaDeEntradaConMinutosEsInvalida() {
        NewEmployeeDto dto = conCambios(empleadoValido(), LUNES_A_VIERNES, LocalTime.of(9, 30), WorkdayType.FULL_TIME, FIN_CONTRATO);

        assertErrorSinInteracciones("employee.invalidStartTimeMinutes", dto);
    }

    @Test
    void entradaAntesDeAperturaEsInvalida() {
        NewEmployeeDto dto = conCambios(empleadoValido(), LUNES_A_VIERNES, LocalTime.of(7, 0), WorkdayType.FULL_TIME, FIN_CONTRATO);

        assertErrorSinInteracciones("employee.invalidStartTime", dto);
    }

    @Test
    void salidaDespuesDeCierreEsInvalida() {
        NewEmployeeDto dto = conCambios(empleadoValido(), LUNES_A_VIERNES, LocalTime.of(15, 0), WorkdayType.FULL_TIME, FIN_CONTRATO);

        assertErrorSinInteracciones("employee.invalidEndTime", dto);
    }

    @Test
    void jornadaQueCruzaMedianocheEsInvalida() {
        NewEmployeeDto dto = conCambios(empleadoValido(), LUNES_A_VIERNES, LocalTime.of(20, 0), WorkdayType.FULL_TIME, FIN_CONTRATO);

        assertErrorSinInteracciones("employee.invalidEndTime", dto);
    }

    @Test
    void fechaDeInicioPasadaEsValida() throws ApplicationException {
        when(userDao.create(any(NewUserDto.class))).thenReturn(7L);
        NewEmployeeDto dto = new NewEmployeeDto(
                "12345678Z", "Ana", "López", "ana@example.com", LocalTime.of(8, 0), LUNES_A_VIERNES,
                LocalDate.now().minusMonths(6), FIN_CONTRATO, WorkdayType.FULL_TIME);

        assertEquals(7L, service.createEmployee(dto));
    }

    @Test
    void fechaDeInicioFuturaEsValida() throws ApplicationException {
        when(userDao.create(any(NewUserDto.class))).thenReturn(7L);
        NewEmployeeDto dto = new NewEmployeeDto(
                "12345678Z", "Ana", "López", "ana@example.com", LocalTime.of(8, 0), LUNES_A_VIERNES,
                LocalDate.now().plusMonths(6), FIN_CONTRATO.plusMonths(6), WorkdayType.FULL_TIME);

        assertEquals(7L, service.createEmployee(dto));
    }

    @Test
    void finDeContratoAnteriorAlInicioEsInvalido() {
        NewEmployeeDto dto = conCambios(empleadoValido(), LUNES_A_VIERNES, LocalTime.of(8, 0), WorkdayType.FULL_TIME,
                INICIO_CONTRATO.minusDays(1));

        assertErrorSinInteracciones("employee.invalidContractEndDate", dto);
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

    @Test
    void listaLosEmpleadosActivosConSuJornadaVigente() {
        WorkdayDto jornadaDeAna = new WorkdayDto(1L, WorkdayType.FULL_TIME, INICIO_CONTRATO, FIN_CONTRATO,
                LocalTime.of(8, 0), LUNES_A_VIERNES, 1L);
        when(userDao.getAllActiveEmployees()).thenReturn(List.of(
                new EmployeeDto(1L, "12345678Z", "Ana", "López", "ana@example.com", null,null),
                new EmployeeDto(2L, "11111111H", "Luis", "Pérez", "luis@example.com", null,null)));
        when(workdayDao.getActiveOn(eq(List.of(1L, 2L)), any(LocalDate.class))).thenReturn(List.of(jornadaDeAna));

        List<EmployeeDto> empleados = service.getAllActiveEmployees();

        assertEquals(2, empleados.size());
        assertEquals(jornadaDeAna, empleados.get(0).workday());
        assertNull(empleados.get(1).workday());
    }

    @Test
    void sinEmpleadosDevuelveListaVacia() {
        when(userDao.getAllActiveEmployees()).thenReturn(List.of());

        assertTrue(service.getAllActiveEmployees().isEmpty());
    }

    @Test
    void desactivarUnEmpleadoExistenteLoDesactiva() throws NotFoundException {
        when(userDao.getById(7L)).thenReturn(Optional.of(new UserDto(7L, "Ana", "López", Role.EMPLOYEE, true)));

        service.deactivateEmployee(7L);

        verify(userDao).deactivate(7L);
    }

    @Test
    void desactivarUnEmpleadoNoTocaSusJornadas() throws NotFoundException {
        when(userDao.getById(7L)).thenReturn(Optional.of(new UserDto(7L, "Ana", "López", Role.EMPLOYEE, true)));

        service.deactivateEmployee(7L);

        verifyNoInteractions(workdayDao);
    }

    @Test
    void desactivarUnEmpleadoInexistenteNoSeEncuentra() {
        when(userDao.getById(99L)).thenReturn(Optional.empty());

        NotFoundException error = assertThrows(NotFoundException.class, () -> service.deactivateEmployee(99L));

        assertEquals("employee.notFound", error.getKey());
        verify(userDao, never()).deactivate(any(Long.class));
    }

    @Test
    void desactivarUnUsuarioQueNoEsEmpleadoNoSeEncuentra() {
        when(userDao.getById(1L)).thenReturn(Optional.of(new UserDto(1L, "Laura", "García", Role.ADMIN, true)));

        NotFoundException error = assertThrows(NotFoundException.class, () -> service.deactivateEmployee(1L));

        assertEquals("employee.notFound", error.getKey());
        verify(userDao, never()).deactivate(any(Long.class));
    }

    @Test
    void desactivarUnEmpleadoYaDesactivadoNoSeEncuentra() {
        when(userDao.getById(7L)).thenReturn(Optional.of(new UserDto(7L, "Ana", "López", Role.EMPLOYEE, false)));

        NotFoundException error = assertThrows(NotFoundException.class, () -> service.deactivateEmployee(7L));

        assertEquals("employee.notFound", error.getKey());
        verify(userDao, never()).deactivate(any(Long.class));
    }

    private NewEmployeeDto empleadoValido() {
        return new NewEmployeeDto(
                "12345678Z", "Ana", "López", "ana@example.com",
                LocalTime.of(8, 0), LUNES_A_VIERNES, INICIO_CONTRATO, FIN_CONTRATO, WorkdayType.FULL_TIME);
    }

    private NewEmployeeDto conCambios(NewEmployeeDto base, Set<DayOfWeek> dias, LocalTime entrada,
                                      WorkdayType tipo, LocalDate fechaFin) {
        return new NewEmployeeDto(
                base.nif(), base.name(), base.surname(), base.email(),
                entrada, dias, base.contractStartDate(), fechaFin, tipo);
    }

    private void assertErrorSinInteracciones(String clave, NewEmployeeDto dto) {
        ApplicationException error = assertThrows(ApplicationException.class, () -> service.createEmployee(dto));
        assertEquals(clave, error.getKey());
        verify(userDao, never()).create(any(NewUserDto.class));
        verifyNoInteractions(workdayDao);
    }
}
