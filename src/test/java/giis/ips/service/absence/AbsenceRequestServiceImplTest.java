package giis.ips.service.absence;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.model.absence.AbsenceBalanceDto;
import giis.ips.domain.model.absence.AbsencePeriod;
import giis.ips.domain.model.absence.AbsenceRequestDto;
import giis.ips.domain.model.absence.AbsenceRequestResult;
import giis.ips.domain.model.absence.AbsenceStatus;
import giis.ips.domain.model.absence.AbsenceType;
import giis.ips.domain.model.absence.NewAbsenceRequestDto;
import giis.ips.domain.model.absence.PendingAbsenceDto;
import giis.ips.domain.model.course.Course;
import giis.ips.domain.model.course.CourseSchedule;
import giis.ips.domain.model.employee.EmployeeDto;
import giis.ips.domain.model.workday.WorkdayDto;
import giis.ips.domain.model.workday.WorkdayType;
import giis.ips.domain.model.repair.RepairOrderDto;
import giis.ips.service.course.CourseDao;
import giis.ips.service.employee.EmployeeDao;
import giis.ips.service.repair.RepairOrderDao;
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
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AbsenceRequestServiceImplTest {

    private static final Set<DayOfWeek> LUNES_A_VIERNES = Set.of(
            DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY);

    private static final Set<DayOfWeek> MARTES_A_SABADO = Set.of(
            DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY);

    private static final long CARLOS_ID = 2L;
    private static final long MARTA_ID = 3L;
    private static final long LUCIA_ID = 4L;
    private static final long TEAM_ID = 1L;
    private static final long ADMIN_ID = 1L;

    // Los tests no deben depender del dia en que se ejecutan
    private static final Clock HOY = Clock.fixed(
            LocalDate.of(2026, 10, 16).atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());

    private static final AbsencePeriod PERIODO_ACTUAL = AbsencePeriod.containing(LocalDate.of(2026, 10, 16));

    private static final LocalDate LUNES = LocalDate.of(2026, 10, 19);
    private static final LocalDate VIERNES = LocalDate.of(2026, 10, 23);
    private static final LocalDate DOMINGO = LocalDate.of(2026, 10, 25);

    private static final EmployeeDto CARLOS_CON_EQUIPO = empleado(CARLOS_ID, TEAM_ID);
    private static final EmployeeDto CARLOS_SIN_EQUIPO = empleado(CARLOS_ID, null);

    @Mock
    private EmployeeDao employeeDao;

    @Mock
    private WorkdayDao workdayDao;

    @Mock
    private AbsenceRequestDao absenceRequestDao;

    @Mock
    private CourseDao courseDao;

    @Mock
    private RepairOrderDao repairOrderDao;

    private AbsenceRequestServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AbsenceRequestServiceImpl(employeeDao, workdayDao, absenceRequestDao, courseDao, repairOrderDao,
                new CoverageCalculator(LocalTime.of(7, 0), LocalTime.of(22, 0), 8, 4), HOY);
    }

    // --- Validaciones que lanzan excepcion ---

    @Test
    void fechaDeFinAnteriorALaDeInicioEsInvalida() {
        assertErrorSinInteracciones("absencerequest.invalidDates", solicitud(AbsenceType.VACATION, VIERNES, LUNES));
    }

    @Test
    void noSePuedeSolicitarUnaAusenciaQueEmpiezaAntesDeHoy() {
        LocalDate ayer = LocalDate.of(2026, 10, 15);
        assertErrorSinInteracciones("absencerequest.pastDate", solicitud(AbsenceType.PERSONAL, ayer, ayer));
    }

    @Test
    void sePuedeSolicitarUnaAusenciaQueEmpiezaHoy() throws ApplicationException {
        LocalDate hoy = LocalDate.of(2026, 10, 16);
        NewAbsenceRequestDto dto = solicitud(AbsenceType.PERSONAL, hoy, hoy);
        stubCarlos(CARLOS_SIN_EQUIPO, hoy, hoy);
        stubSaldoYSolapamiento(AbsenceType.PERSONAL, 0, false, hoy, hoy);

        assertEquals(AbsenceStatus.PENDING, service.createAbsenceRequest(dto).status());
    }

    // --- Periodo actual: del 1 de febrero de 2026 al 31 de enero de 2027 ---

    @Test
    void noSePuedeSolicitarUnaAusenciaDelPeriodoSiguiente() {
        assertErrorSinInteracciones("absencerequest.outsideCurrentPeriod",
                solicitud(AbsenceType.VACATION, LocalDate.of(2027, 3, 1), LocalDate.of(2027, 3, 5)));
    }

    @Test
    void unaAusenciaNoPuedeTerminarEnElPeriodoSiguiente() {
        assertErrorSinInteracciones("absencerequest.outsideCurrentPeriod",
                solicitud(AbsenceType.VACATION, LocalDate.of(2027, 1, 29), LocalDate.of(2027, 2, 2)));
    }

    @Test
    void unaAusenciaPuedeCambiarDeAnioNaturalDentroDelPeriodo() throws ApplicationException {
        LocalDate inicio = LocalDate.of(2026, 12, 28);
        LocalDate fin = LocalDate.of(2027, 1, 4);
        NewAbsenceRequestDto dto = solicitud(AbsenceType.VACATION, inicio, fin);
        stubCarlosConContratoHasta(LocalDate.of(2027, 1, 31), inicio, fin);
        stubSaldoYSolapamiento(AbsenceType.VACATION, 0, false, inicio, fin);

        assertEquals(AbsenceStatus.PENDING, service.createAbsenceRequest(dto).status());
        verify(absenceRequestDao).insert(dto, 6, AbsenceStatus.PENDING, null);
    }

    @Test
    void sePuedeSolicitarHastaElUltimoDiaDelPeriodo() throws ApplicationException {
        LocalDate viernes = LocalDate.of(2027, 1, 29);
        LocalDate ultimoDia = LocalDate.of(2027, 1, 31);
        NewAbsenceRequestDto dto = solicitud(AbsenceType.PERSONAL, viernes, ultimoDia);
        stubCarlosConContratoHasta(ultimoDia, viernes, ultimoDia);
        stubSaldoYSolapamiento(AbsenceType.PERSONAL, 0, false, viernes, ultimoDia);

        assertEquals(AbsenceStatus.PENDING, service.createAbsenceRequest(dto).status());
    }

    @Test
    void elEmpleadoDebeExistirYEstarActivo() {
        when(employeeDao.getActiveById(CARLOS_ID)).thenReturn(Optional.empty());

        assertError("employee.notFound", solicitud(AbsenceType.VACATION, LUNES, VIERNES));
        verifyNoInteractions(workdayDao, absenceRequestDao);
    }

    @Test
    void sinJornadaEnEsasFechasEsUnError() {
        when(employeeDao.getActiveById(CARLOS_ID)).thenReturn(Optional.of(CARLOS_SIN_EQUIPO));
        when(workdayDao.getActiveBetween(List.of(CARLOS_ID), LUNES, VIERNES)).thenReturn(List.of());

        assertError("absencerequest.noWorkday", solicitud(AbsenceType.VACATION, LUNES, VIERNES));
        verifyNoInteractions(absenceRequestDao);
    }

    @Test
    void lasFechasDebenEstarDentroDelContrato() {
        WorkdayDto contratoQueTerminaElMartes = new WorkdayDto(1L, WorkdayType.FULL_TIME,
                LocalDate.of(2026, 1, 1), LUNES.plusDays(1), LocalTime.of(8, 0), LUNES_A_VIERNES, CARLOS_ID);
        when(employeeDao.getActiveById(CARLOS_ID)).thenReturn(Optional.of(CARLOS_SIN_EQUIPO));
        when(workdayDao.getActiveBetween(List.of(CARLOS_ID), LUNES, VIERNES))
                .thenReturn(List.of(contratoQueTerminaElMartes));

        assertError("absencerequest.outsideContract", solicitud(AbsenceType.VACATION, LUNES, VIERNES));
        verifyNoInteractions(absenceRequestDao);
    }

    @Test
    void unPeriodoSinDiasLaborablesEsUnError() {
        LocalDate sabado = LocalDate.of(2026, 10, 24);
        stubCarlos(CARLOS_SIN_EQUIPO, sabado, DOMINGO);

        assertError("absencerequest.noWorkingDays", solicitud(AbsenceType.VACATION, sabado, DOMINGO));
        verifyNoInteractions(absenceRequestDao);
    }

    // --- Solicitudes que se registran ---

    @Test
    void solicitudValidaDeEmpleadoSinEquipoQuedaPendiente() throws ApplicationException {
        NewAbsenceRequestDto dto = solicitud(AbsenceType.VACATION, LUNES, VIERNES);
        stubCarlos(CARLOS_SIN_EQUIPO, LUNES, VIERNES);
        stubSaldoYSolapamiento(AbsenceType.VACATION, 0, false, LUNES, VIERNES);
        when(absenceRequestDao.insert(dto, 5, AbsenceStatus.PENDING, null)).thenReturn(7L);

        AbsenceRequestResult result = service.createAbsenceRequest(dto);

        assertEquals(7L, result.id());
        assertEquals(AbsenceStatus.PENDING, result.status());
        assertNull(result.reasonKey());
        verify(employeeDao, never()).findActiveTeammateIds(anyLong(), anyLong());
    }

    @Test
    void soloSeCuentanLosDiasQueElEmpleadoTrabaja() throws ApplicationException {
        NewAbsenceRequestDto dto = solicitud(AbsenceType.VACATION, LUNES, DOMINGO);
        stubCarlos(CARLOS_SIN_EQUIPO, LUNES, DOMINGO);
        stubSaldoYSolapamiento(AbsenceType.VACATION, 0, false, LUNES, DOMINGO);

        service.createAbsenceRequest(dto);

        verify(absenceRequestDao).insert(dto, 5, AbsenceStatus.PENDING, null);
    }

    @Test
    void siSeSolapaConOtraSolicitudSeRegistraRechazada() throws ApplicationException {
        NewAbsenceRequestDto dto = solicitud(AbsenceType.VACATION, LUNES, VIERNES);
        stubCarlos(CARLOS_CON_EQUIPO, LUNES, VIERNES);
        when(absenceRequestDao.existsOverlap(CARLOS_ID, LUNES, VIERNES)).thenReturn(true);

        assertRechazada("absencerequest.existsOverlap", dto, 5);
        verify(absenceRequestDao, never()).usedDays(anyLong(), any(), any());
        verify(employeeDao, never()).findActiveTeammateIds(anyLong(), anyLong());
    }

    @Test
    void lasFechasSeCompruebanAntesQueElSolapamiento() {
        LocalDate ayer = LocalDate.of(2026, 10, 15);

        assertErrorSinInteracciones("absencerequest.pastDate", solicitud(AbsenceType.PERSONAL, ayer, ayer));
    }

    @Test
    void vacacionesQueSuperanLos22DiasSeRechazan() throws ApplicationException {
        NewAbsenceRequestDto dto = solicitud(AbsenceType.VACATION, LUNES, VIERNES);
        stubCarlos(CARLOS_SIN_EQUIPO, LUNES, VIERNES);
        stubSaldoYSolapamiento(AbsenceType.VACATION, 18, false, LUNES, VIERNES);

        assertRechazada("absencerequest.insufficientBalance", dto, 5);
    }

    @Test
    void vacacionesQueAgotanJustoLos22DiasSeAceptan() throws ApplicationException {
        NewAbsenceRequestDto dto = solicitud(AbsenceType.VACATION, LUNES, VIERNES);
        stubCarlos(CARLOS_SIN_EQUIPO, LUNES, VIERNES);
        stubSaldoYSolapamiento(AbsenceType.VACATION, 17, false, LUNES, VIERNES);

        assertEquals(AbsenceStatus.PENDING, service.createAbsenceRequest(dto).status());
    }

    @Test
    void asuntosPropiosQueSuperanLos11DiasSeRechazan() throws ApplicationException {
        NewAbsenceRequestDto dto = solicitud(AbsenceType.PERSONAL, LUNES, VIERNES);
        stubCarlos(CARLOS_SIN_EQUIPO, LUNES, VIERNES);
        stubSaldoYSolapamiento(AbsenceType.PERSONAL, 7, false, LUNES, VIERNES);

        assertRechazada("absencerequest.insufficientBalance", dto, 5);
    }

    // --- Entrenadores con cursos ---

    @Test
    void siElEntrenadorImparteUnCursoEnEsasFechasLaSolicitudSeRechaza() throws ApplicationException {
        NewAbsenceRequestDto dto = solicitud(AbsenceType.VACATION, LUNES, VIERNES);
        stubCarlos(CARLOS_SIN_EQUIPO, LUNES, VIERNES);
        stubSaldoYSolapamiento(AbsenceType.VACATION, 0, false, LUNES, VIERNES);
        when(courseDao.findByInstructorBetween(CARLOS_ID, LUNES, VIERNES))
                .thenReturn(List.of(cursoDeCarlos(LUNES.minusWeeks(2), LUNES.plusWeeks(6), DayOfWeek.WEDNESDAY)));

        assertRechazada("absencerequest.instructorHasCourse", dto, 5);
    }

    @Test
    void unCursoConLaSesionCanceladaNoImpideLaAusencia() throws ApplicationException {
        NewAbsenceRequestDto dto = solicitud(AbsenceType.VACATION, LUNES, VIERNES);
        stubCarlos(CARLOS_SIN_EQUIPO, LUNES, VIERNES);
        stubSaldoYSolapamiento(AbsenceType.VACATION, 0, false, LUNES, VIERNES);
        when(courseDao.findByInstructorBetween(CARLOS_ID, LUNES, VIERNES))
                .thenReturn(List.of(cursoDeCarlos(LUNES.minusWeeks(2), LUNES.plusWeeks(6), DayOfWeek.WEDNESDAY)));
        when(repairOrderDao.findBlockingBetween(1L, LUNES.atStartOfDay(), VIERNES.plusDays(1).atStartOfDay()))
                .thenReturn(List.of(new RepairOrderDto(1L, 3L, 1L, 9L, "Cambiar el cristal", 2,
                        LUNES.atStartOfDay(), LUNES.plusDays(2).atTime(16, 0), LUNES.plusDays(2).atTime(18, 0),
                        null, null)));

        assertEquals(AbsenceStatus.PENDING, service.createAbsenceRequest(dto).status());
    }

    @Test
    void unCursoSinSesionesEnLosDiasDeLaAusenciaNoLaImpide() throws ApplicationException {
        NewAbsenceRequestDto dto = solicitud(AbsenceType.VACATION, LUNES, VIERNES);
        stubCarlos(CARLOS_SIN_EQUIPO, LUNES, VIERNES);
        stubSaldoYSolapamiento(AbsenceType.VACATION, 0, false, LUNES, VIERNES);
        // El curso se imparte los domingos, que no caen en la ausencia
        when(courseDao.findByInstructorBetween(CARLOS_ID, LUNES, VIERNES))
                .thenReturn(List.of(cursoDeCarlos(LUNES.minusWeeks(2), LUNES.plusWeeks(6), DayOfWeek.SUNDAY)));

        assertEquals(AbsenceStatus.PENDING, service.createAbsenceRequest(dto).status());
    }

    @Test
    void noSePuedeAprobarLaAusenciaDeUnEntrenadorQueImparteUnCurso() {
        when(absenceRequestDao.findById(7L))
                .thenReturn(Optional.of(guardada(7L, CARLOS_ID, AbsenceStatus.PENDING, LUNES, VIERNES)));
        when(employeeDao.getActiveById(CARLOS_ID)).thenReturn(Optional.of(CARLOS_SIN_EQUIPO));
        when(courseDao.findByInstructorBetween(CARLOS_ID, LUNES, VIERNES))
                .thenReturn(List.of(cursoDeCarlos(LUNES, VIERNES, DayOfWeek.MONDAY)));

        ApplicationException e = assertThrows(ApplicationException.class,
                () -> service.approve(7L, ADMIN_ID, "ok"));
        assertEquals("absencerequest.instructorHasCourse", e.getKey());
        verify(absenceRequestDao, never()).resolve(anyLong(), any(), any(), any());
    }

    // --- Cobertura del equipo ---

    @Test
    void siNoHayCompanerosEnElEquipoSeRechazaPorCobertura() throws ApplicationException {
        NewAbsenceRequestDto dto = solicitud(AbsenceType.VACATION, LUNES, VIERNES);
        stubCarlos(CARLOS_CON_EQUIPO, LUNES, VIERNES);
        stubSaldoYSolapamiento(AbsenceType.VACATION, 0, false, LUNES, VIERNES);
        when(employeeDao.findActiveTeammateIds(TEAM_ID, CARLOS_ID)).thenReturn(List.of());

        assertRechazada("absencerequest.noCoverage", dto, 5);
    }

    @Test
    void siUnCompaneroTrabajaTodosEsosDiasLaSolicitudQuedaPendiente() throws ApplicationException {
        NewAbsenceRequestDto dto = solicitud(AbsenceType.VACATION, LUNES, VIERNES);
        stubCarlos(CARLOS_CON_EQUIPO, LUNES, VIERNES);
        stubSaldoYSolapamiento(AbsenceType.VACATION, 0, false, LUNES, VIERNES);
        stubCompanera(LUNES_A_VIERNES, List.of(), LUNES, VIERNES);

        assertEquals(AbsenceStatus.PENDING, service.createAbsenceRequest(dto).status());
        verify(absenceRequestDao).insert(dto, 5, AbsenceStatus.PENDING, null);
    }

    @Test
    void siElCompaneroEstaAusenteAlgunDiaSeRechazaPorCobertura() throws ApplicationException {
        NewAbsenceRequestDto dto = solicitud(AbsenceType.VACATION, LUNES, VIERNES);
        stubCarlos(CARLOS_CON_EQUIPO, LUNES, VIERNES);
        stubSaldoYSolapamiento(AbsenceType.VACATION, 0, false, LUNES, VIERNES);
        LocalDate miercoles = LUNES.plusDays(2);
        stubCompanera(LUNES_A_VIERNES, List.of(ausenciaAprobada(MARTA_ID, miercoles, miercoles)), LUNES, VIERNES);

        assertRechazada("absencerequest.noCoverage", dto, 5);
    }

    @Test
    void siElCompaneroNoTrabajaAlgunDiaSeRechazaPorCobertura() throws ApplicationException {
        NewAbsenceRequestDto dto = solicitud(AbsenceType.PERSONAL, LUNES, LUNES);
        stubCarlos(CARLOS_CON_EQUIPO, LUNES, LUNES);
        stubSaldoYSolapamiento(AbsenceType.PERSONAL, 0, false, LUNES, LUNES);
        stubCompanera(MARTES_A_SABADO, List.of(), LUNES, LUNES);

        assertRechazada("absencerequest.noCoverage", dto, 1);
    }

    @Test
    void siElCompaneroTrabajaEseDiaPeroNoCubreTodasLasHorasSeRechazaPorCobertura() throws ApplicationException {
        NewAbsenceRequestDto dto = solicitud(AbsenceType.PERSONAL, LUNES, LUNES);
        stubCarlos(CARLOS_CON_EQUIPO, LUNES, LUNES);
        stubSaldoYSolapamiento(AbsenceType.PERSONAL, 0, false, LUNES, LUNES);
        // Carlos trabaja de 8 a 16 y Marta solo de 8 a 12
        stubCompaneras(LUNES, LUNES, jornada(2L, MARTA_ID, WorkdayType.PART_TIME, 8, LUNES_A_VIERNES));

        assertRechazada("absencerequest.noCoverage", dto, 1);
    }

    @Test
    void variosCompanerosPuedenCubrirElTurnoEntreTodos() throws ApplicationException {
        NewAbsenceRequestDto dto = solicitud(AbsenceType.PERSONAL, LUNES, LUNES);
        stubCarlos(CARLOS_CON_EQUIPO, LUNES, LUNES);
        stubSaldoYSolapamiento(AbsenceType.PERSONAL, 0, false, LUNES, LUNES);
        // Carlos trabaja de 8 a 16; Marta de 7 a 11 y Lucia de 11 a 19
        stubCompaneras(LUNES, LUNES,
                jornada(2L, MARTA_ID, WorkdayType.PART_TIME, 7, LUNES_A_VIERNES),
                jornada(3L, LUCIA_ID, WorkdayType.FULL_TIME, 11, LUNES_A_VIERNES));

        assertEquals(AbsenceStatus.PENDING, service.createAbsenceRequest(dto).status());
    }

    @Test
    void siUnCompaneroCubreElTurnoPeroOtroNoLaSolicitudQuedaPendiente() throws ApplicationException {
        NewAbsenceRequestDto dto = solicitud(AbsenceType.PERSONAL, LUNES, LUNES);
        stubCarlos(CARLOS_CON_EQUIPO, LUNES, LUNES);
        stubSaldoYSolapamiento(AbsenceType.PERSONAL, 0, false, LUNES, LUNES);
        stubCompaneras(LUNES, LUNES,
                jornada(2L, MARTA_ID, WorkdayType.PART_TIME, 18, LUNES_A_VIERNES),
                jornada(3L, LUCIA_ID, WorkdayType.FULL_TIME, 8, LUNES_A_VIERNES));

        assertEquals(AbsenceStatus.PENDING, service.createAbsenceRequest(dto).status());
    }

    // --- Saldo ---

    @Test
    void elSaldoTieneUnElementoPorTipoConLosDiasUsados() {
        when(absenceRequestDao.usedDays(CARLOS_ID, AbsenceType.VACATION, PERIODO_ACTUAL)).thenReturn(5);
        when(absenceRequestDao.usedDays(CARLOS_ID, AbsenceType.PERSONAL, PERIODO_ACTUAL)).thenReturn(0);

        List<AbsenceBalanceDto> saldo = service.balances(CARLOS_ID, PERIODO_ACTUAL);

        assertEquals(List.of(new AbsenceBalanceDto(AbsenceType.VACATION, 5),
                new AbsenceBalanceDto(AbsenceType.PERSONAL, 0)), saldo);
        assertEquals(17, saldo.get(0).remaining());
        assertEquals(11, saldo.get(1).remaining());
    }

    // --- Listados ---

    @Test
    void listMineDevuelveLasSolicitudesDelEmpleado() {
        List<AbsenceRequestDto> suyas = List.of(guardada(7L, CARLOS_ID, AbsenceStatus.PENDING, LUNES, VIERNES));
        when(absenceRequestDao.findByRequester(CARLOS_ID)).thenReturn(suyas);

        assertEquals(suyas, service.listMine(CARLOS_ID));
    }

    @Test
    void listMineDeUnEmpleadoSinSolicitudesEstaVacia() {
        when(absenceRequestDao.findByRequester(CARLOS_ID)).thenReturn(List.of());

        assertTrue(service.listMine(CARLOS_ID).isEmpty());
    }

    @Test
    void listPendingDevuelveLasSolicitudesPendientes() {
        List<PendingAbsenceDto> pendientes = List.of(new PendingAbsenceDto(
                guardada(7L, CARLOS_ID, AbsenceStatus.PENDING, LUNES, VIERNES), CARLOS_CON_EQUIPO, "Mantenimiento Norte"));
        when(absenceRequestDao.findPending()).thenReturn(pendientes);

        assertEquals(pendientes, service.listPending());
    }

    @Test
    void listPendingSinPendientesEstaVacia() {
        when(absenceRequestDao.findPending()).thenReturn(List.of());

        assertTrue(service.listPending().isEmpty());
    }

    // --- Cancelar ---

    @Test
    void cancelarUnaSolicitudPendientePropiaNoLanzaError() throws ApplicationException {
        when(absenceRequestDao.cancel(7L, CARLOS_ID)).thenReturn(true);

        service.cancel(7L, CARLOS_ID);

        verify(absenceRequestDao).cancel(7L, CARLOS_ID);
    }

    @Test
    void siNoSePuedeCancelarSeLanzaError() {
        when(absenceRequestDao.cancel(7L, CARLOS_ID)).thenReturn(false);

        ApplicationException e = assertThrows(ApplicationException.class, () -> service.cancel(7L, CARLOS_ID));
        assertEquals("absencerequest.cannotCancel", e.getKey());
    }

    // --- Rechazar ---

    @Test
    void rechazarSinMotivoEsUnError() {
        for (String motivo : new String[] {null, "", "   "}) {
            ApplicationException e = assertThrows(ApplicationException.class,
                    () -> service.reject(7L, ADMIN_ID, motivo));
            assertEquals("absencerequest.reasonRequired", e.getKey());
        }
        verifyNoInteractions(absenceRequestDao);
    }

    @Test
    void rechazarUnaSolicitudQueNoEstaPendienteEsUnError() {
        when(absenceRequestDao.findById(7L))
                .thenReturn(Optional.of(guardada(7L, CARLOS_ID, AbsenceStatus.APPROVED, LUNES, VIERNES)));

        ApplicationException e = assertThrows(ApplicationException.class,
                () -> service.reject(7L, ADMIN_ID, "Temporada alta"));
        assertEquals("absencerequest.notFound", e.getKey());
        verify(absenceRequestDao, never()).resolve(anyLong(), any(), any(), any());
    }

    @Test
    void rechazarGuardaElMotivoYElAdministrador() throws ApplicationException {
        when(absenceRequestDao.findById(7L))
                .thenReturn(Optional.of(guardada(7L, CARLOS_ID, AbsenceStatus.PENDING, LUNES, VIERNES)));
        when(employeeDao.getActiveById(CARLOS_ID)).thenReturn(Optional.of(CARLOS_SIN_EQUIPO));
        when(absenceRequestDao.resolve(7L, AbsenceStatus.REJECTED, "Temporada alta", ADMIN_ID)).thenReturn(true);

        service.reject(7L, ADMIN_ID, "Temporada alta");

        verify(absenceRequestDao).resolve(7L, AbsenceStatus.REJECTED, "Temporada alta", ADMIN_ID);
    }

    @Test
    void rechazarLaSolicitudDeUnEmpleadoDesactivadoEsUnError() {
        when(absenceRequestDao.findById(7L))
                .thenReturn(Optional.of(guardada(7L, CARLOS_ID, AbsenceStatus.PENDING, LUNES, VIERNES)));
        when(employeeDao.getActiveById(CARLOS_ID)).thenReturn(Optional.empty());

        ApplicationException e = assertThrows(ApplicationException.class,
                () -> service.reject(7L, ADMIN_ID, "Temporada alta"));
        assertEquals("absencerequest.notFound", e.getKey());
        verify(absenceRequestDao, never()).resolve(anyLong(), any(), any(), any());
    }

    // --- Aprobar ---

    @Test
    void aprobarUnaSolicitudQueNoExisteEsUnError() {
        when(absenceRequestDao.findById(7L)).thenReturn(Optional.empty());

        ApplicationException e = assertThrows(ApplicationException.class,
                () -> service.approve(7L, ADMIN_ID, "ok"));
        assertEquals("absencerequest.notFound", e.getKey());
    }

    @Test
    void aprobarUnaSolicitudQueNoEstaPendienteEsUnError() {
        when(absenceRequestDao.findById(7L))
                .thenReturn(Optional.of(guardada(7L, CARLOS_ID, AbsenceStatus.CANCELLED, LUNES, VIERNES)));

        ApplicationException e = assertThrows(ApplicationException.class,
                () -> service.approve(7L, ADMIN_ID, "ok"));
        assertEquals("absencerequest.notFound", e.getKey());
        verify(absenceRequestDao, never()).resolve(anyLong(), any(), any(), any());
    }

    @Test
    void aprobarLaSolicitudDeUnEmpleadoDesactivadoEsUnError() {
        when(absenceRequestDao.findById(7L))
                .thenReturn(Optional.of(guardada(7L, CARLOS_ID, AbsenceStatus.PENDING, LUNES, VIERNES)));
        when(employeeDao.getActiveById(CARLOS_ID)).thenReturn(Optional.empty());

        ApplicationException e = assertThrows(ApplicationException.class,
                () -> service.approve(7L, ADMIN_ID, "ok"));
        assertEquals("absencerequest.notFound", e.getKey());
        verify(absenceRequestDao, never()).resolve(anyLong(), any(), any(), any());
    }

    @Test
    void aprobarSinCoberturaEsUnErrorYNoSeResuelve() {
        when(absenceRequestDao.findById(7L))
                .thenReturn(Optional.of(guardada(7L, CARLOS_ID, AbsenceStatus.PENDING, LUNES, VIERNES)));
        stubCarlos(CARLOS_CON_EQUIPO, LUNES, VIERNES);
        when(employeeDao.findActiveTeammateIds(TEAM_ID, CARLOS_ID)).thenReturn(List.of());

        ApplicationException e = assertThrows(ApplicationException.class,
                () -> service.approve(7L, ADMIN_ID, "ok"));
        assertEquals("absencerequest.noCoverage", e.getKey());
        verify(absenceRequestDao, never()).resolve(anyLong(), any(), any(), any());
    }

    @Test
    void aprobarDeUnEmpleadoSinEquipoNoRevisaOtrasSolicitudes() throws ApplicationException {
        when(absenceRequestDao.findById(7L))
                .thenReturn(Optional.of(guardada(7L, CARLOS_ID, AbsenceStatus.PENDING, LUNES, VIERNES)));
        stubCarlos(CARLOS_SIN_EQUIPO, LUNES, VIERNES);
        when(absenceRequestDao.resolve(7L, AbsenceStatus.APPROVED, "ok", ADMIN_ID)).thenReturn(true);

        service.approve(7L, ADMIN_ID, "ok");

        verify(absenceRequestDao).resolve(7L, AbsenceStatus.APPROVED, "ok", ADMIN_ID);
        verify(absenceRequestDao, never()).findOverlapping(any(), eq(AbsenceStatus.PENDING), any(), any());
    }

    @Test
    void aprobarSinMotivoGuardaElMotivoVacio() throws ApplicationException {
        when(absenceRequestDao.findById(7L))
                .thenReturn(Optional.of(guardada(7L, CARLOS_ID, AbsenceStatus.PENDING, LUNES, VIERNES)));
        stubCarlos(CARLOS_SIN_EQUIPO, LUNES, VIERNES);
        when(absenceRequestDao.resolve(7L, AbsenceStatus.APPROVED, null, ADMIN_ID)).thenReturn(true);

        service.approve(7L, ADMIN_ID, null);

        verify(absenceRequestDao).resolve(7L, AbsenceStatus.APPROVED, null, ADMIN_ID);
    }

    @Test
    void aprobarDeniegaLasPendientesDeCompanerosQueSeQuedanSinCobertura() throws ApplicationException {
        // Carlos y Marta trabajan de 8 a 16 y solo se tienen el uno al otro
        AbsenceRequestDto deCarlos = guardada(7L, CARLOS_ID, AbsenceStatus.PENDING, LUNES, VIERNES);
        AbsenceRequestDto deMarta = guardada(8L, MARTA_ID, AbsenceStatus.PENDING, LUNES, VIERNES);
        when(absenceRequestDao.findById(7L)).thenReturn(Optional.of(deCarlos));
        stubEmpleado(CARLOS_CON_EQUIPO, LUNES, VIERNES);
        stubEmpleado(empleado(MARTA_ID, TEAM_ID), LUNES, VIERNES);

        when(employeeDao.findActiveTeammateIds(TEAM_ID, CARLOS_ID)).thenReturn(List.of(MARTA_ID));
        when(absenceRequestDao.findOverlapping(List.of(MARTA_ID), AbsenceStatus.APPROVED, LUNES, VIERNES))
                .thenReturn(List.of());
        when(absenceRequestDao.findOverlapping(List.of(MARTA_ID), AbsenceStatus.PENDING, LUNES, VIERNES))
                .thenReturn(List.of(deMarta));
        when(absenceRequestDao.resolve(7L, AbsenceStatus.APPROVED, "ok", ADMIN_ID)).thenReturn(true);

        // Al revisar la de Marta, Carlos ya cuenta como ausente
        when(employeeDao.findActiveTeammateIds(TEAM_ID, MARTA_ID)).thenReturn(List.of(CARLOS_ID));
        when(absenceRequestDao.findOverlapping(List.of(CARLOS_ID), AbsenceStatus.APPROVED, LUNES, VIERNES))
                .thenReturn(List.of(ausenciaAprobada(CARLOS_ID, LUNES, VIERNES)));

        service.approve(7L, ADMIN_ID, "ok");

        verify(absenceRequestDao).resolve(7L, AbsenceStatus.APPROVED, "ok", ADMIN_ID);
        verify(absenceRequestDao).resolve(8L, AbsenceStatus.REJECTED, "absencerequest.noCoverage", null);
    }

    @Test
    void aprobarNoTocaLasPendientesDeCompanerosQueSiguenCubiertas() throws ApplicationException {
        // Lucia tambien trabaja de 8 a 16, asi que puede cubrir a Marta aunque Carlos falte
        AbsenceRequestDto deCarlos = guardada(7L, CARLOS_ID, AbsenceStatus.PENDING, LUNES, VIERNES);
        AbsenceRequestDto deMarta = guardada(8L, MARTA_ID, AbsenceStatus.PENDING, LUNES, VIERNES);
        when(absenceRequestDao.findById(7L)).thenReturn(Optional.of(deCarlos));
        stubEmpleado(CARLOS_CON_EQUIPO, LUNES, VIERNES);
        stubEmpleado(empleado(MARTA_ID, TEAM_ID), LUNES, VIERNES);

        List<Long> deCarlosSonMartaYLucia = List.of(MARTA_ID, LUCIA_ID);
        when(employeeDao.findActiveTeammateIds(TEAM_ID, CARLOS_ID)).thenReturn(deCarlosSonMartaYLucia);
        when(absenceRequestDao.findOverlapping(deCarlosSonMartaYLucia, AbsenceStatus.APPROVED, LUNES, VIERNES))
                .thenReturn(List.of());
        when(workdayDao.getActiveBetween(deCarlosSonMartaYLucia, LUNES, VIERNES)).thenReturn(List.of(
                jornada(2L, MARTA_ID, LUNES_A_VIERNES), jornada(3L, LUCIA_ID, LUNES_A_VIERNES)));
        when(absenceRequestDao.findOverlapping(deCarlosSonMartaYLucia, AbsenceStatus.PENDING, LUNES, VIERNES))
                .thenReturn(List.of(deMarta));
        when(absenceRequestDao.resolve(7L, AbsenceStatus.APPROVED, "ok", ADMIN_ID)).thenReturn(true);

        List<Long> deMartaSonCarlosYLucia = List.of(CARLOS_ID, LUCIA_ID);
        when(employeeDao.findActiveTeammateIds(TEAM_ID, MARTA_ID)).thenReturn(deMartaSonCarlosYLucia);
        when(absenceRequestDao.findOverlapping(deMartaSonCarlosYLucia, AbsenceStatus.APPROVED, LUNES, VIERNES))
                .thenReturn(List.of(ausenciaAprobada(CARLOS_ID, LUNES, VIERNES)));
        when(workdayDao.getActiveBetween(deMartaSonCarlosYLucia, LUNES, VIERNES)).thenReturn(List.of(
                jornada(1L, CARLOS_ID, LUNES_A_VIERNES), jornada(3L, LUCIA_ID, LUNES_A_VIERNES)));

        service.approve(7L, ADMIN_ID, "ok");

        verify(absenceRequestDao, never()).resolve(eq(8L), any(), any(), any());
    }

    // --- Utilidades ---

    private void stubEmpleado(EmployeeDto empleado, LocalDate inicio, LocalDate fin) {
        when(employeeDao.getActiveById(empleado.id())).thenReturn(Optional.of(empleado));
        when(workdayDao.getActiveBetween(List.of(empleado.id()), inicio, fin))
                .thenReturn(List.of(jornada(empleado.id(), empleado.id(), LUNES_A_VIERNES)));
    }

    private static AbsenceRequestDto guardada(long id, long userId, AbsenceStatus estado,
                                              LocalDate inicio, LocalDate fin) {
        int dias = (int) inicio.datesUntil(fin.plusDays(1)).count();
        return new AbsenceRequestDto(id, AbsenceType.VACATION, inicio, fin, dias,
                estado, null, null, null, userId, null);
    }

    private static Course cursoDeCarlos(LocalDate inicio, LocalDate fin, DayOfWeek dia) {
        return new Course(5L, "Natacion", new CourseSchedule(inicio, fin, LocalTime.of(17, 0), 60, Set.of(dia)),
                10, 1L, CARLOS_ID);
    }

    private void stubCarlos(EmployeeDto carlos, LocalDate inicio, LocalDate fin) {
        when(employeeDao.getActiveById(CARLOS_ID)).thenReturn(Optional.of(carlos));
        when(workdayDao.getActiveBetween(List.of(CARLOS_ID), inicio, fin))
                .thenReturn(List.of(jornada(1L, CARLOS_ID, LUNES_A_VIERNES)));
    }

    private void stubCarlosConContratoHasta(LocalDate finContrato, LocalDate inicio, LocalDate fin) {
        when(employeeDao.getActiveById(CARLOS_ID)).thenReturn(Optional.of(CARLOS_SIN_EQUIPO));
        when(workdayDao.getActiveBetween(List.of(CARLOS_ID), inicio, fin)).thenReturn(List.of(
                new WorkdayDto(1L, WorkdayType.FULL_TIME, LocalDate.of(2026, 1, 1), finContrato,
                        LocalTime.of(8, 0), LUNES_A_VIERNES, CARLOS_ID)));
    }

    private void stubSaldoYSolapamiento(AbsenceType tipo, int usados, boolean solapa, LocalDate inicio, LocalDate fin) {
        when(absenceRequestDao.usedDays(CARLOS_ID, tipo, PERIODO_ACTUAL)).thenReturn(usados);
        when(absenceRequestDao.existsOverlap(CARLOS_ID, inicio, fin)).thenReturn(solapa);
    }

    private void stubCompanera(Set<DayOfWeek> dias, List<AbsenceRequestDto> ausencias, LocalDate inicio, LocalDate fin) {
        List<Long> companeros = List.of(MARTA_ID);
        when(employeeDao.findActiveTeammateIds(TEAM_ID, CARLOS_ID)).thenReturn(companeros);
        when(absenceRequestDao.findOverlapping(companeros, AbsenceStatus.APPROVED, inicio, fin)).thenReturn(ausencias);
        when(workdayDao.getActiveBetween(companeros, inicio, fin)).thenReturn(List.of(jornada(2L, MARTA_ID, dias)));
    }

    private void stubCompaneras(LocalDate inicio, LocalDate fin, WorkdayDto... jornadas) {
        List<Long> companeros = Arrays.stream(jornadas).map(WorkdayDto::userId).toList();
        when(employeeDao.findActiveTeammateIds(TEAM_ID, CARLOS_ID)).thenReturn(companeros);
        when(absenceRequestDao.findOverlapping(companeros, AbsenceStatus.APPROVED, inicio, fin)).thenReturn(List.of());
        when(workdayDao.getActiveBetween(companeros, inicio, fin)).thenReturn(List.of(jornadas));
    }

    private void assertRechazada(String clave, NewAbsenceRequestDto dto, int dias) throws ApplicationException {
        when(absenceRequestDao.insert(dto, dias, AbsenceStatus.REJECTED, clave)).thenReturn(9L);

        AbsenceRequestResult result = service.createAbsenceRequest(dto);

        assertEquals(9L, result.id());
        assertEquals(AbsenceStatus.REJECTED, result.status());
        assertEquals(clave, result.reasonKey());
    }

    private void assertError(String clave, NewAbsenceRequestDto dto) {
        ApplicationException e = assertThrows(ApplicationException.class, () -> service.createAbsenceRequest(dto));
        assertEquals(clave, e.getKey());
    }

    private void assertErrorSinInteracciones(String clave, NewAbsenceRequestDto dto) {
        assertError(clave, dto);
        verifyNoInteractions(employeeDao, workdayDao, absenceRequestDao);
    }

    private static NewAbsenceRequestDto solicitud(AbsenceType tipo, LocalDate inicio, LocalDate fin) {
        return new NewAbsenceRequestDto(tipo, inicio, fin, CARLOS_ID);
    }

    private static WorkdayDto jornada(long id, long userId, Set<DayOfWeek> dias) {
        return jornada(id, userId, WorkdayType.FULL_TIME, 8, dias);
    }

    private static WorkdayDto jornada(long id, long userId, WorkdayType tipo, int hora, Set<DayOfWeek> dias) {
        return new WorkdayDto(id, tipo, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                LocalTime.of(hora, 0), dias, userId);
    }

    private static EmployeeDto empleado(long id, Long teamId) {
        return new EmployeeDto(id, "11111111H", "Carlos", "Martínez Ruiz", "carlos@example.com", null, teamId);
    }

    private static AbsenceRequestDto ausenciaAprobada(long userId, LocalDate inicio, LocalDate fin) {
        int dias = (int) inicio.datesUntil(fin.plusDays(1)).count();
        return new AbsenceRequestDto(null, AbsenceType.VACATION, inicio, fin, dias,
                AbsenceStatus.APPROVED, null, null, null, userId, 1L);
    }
}
