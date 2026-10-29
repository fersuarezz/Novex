package giis.ips.service.team;

import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.facility.TypeUsage;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.team.EmployeeScheduleDto;
import giis.ips.domain.model.team.NewTeamDto;
import giis.ips.domain.model.team.TeamDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.domain.model.workday.WorkdayDto;
import giis.ips.domain.model.workday.WorkdayType;
import giis.ips.service.facility.FacilityDao;
import giis.ips.service.employee.EmployeeDao;
import giis.ips.service.workday.WorkdayDao;
import giis.ips.util.CoverageCalculator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TeamServiceImplTest {
    private static final FacilityTypeDto OTHER = new FacilityTypeDto("OTHER", TypeUsage.INDIVIDUAL);

    private static final LocalDate HOY = LocalDate.of(2026, 10, 4);

    @Mock
    private TeamDao teamDao;
    @Mock
    private EmployeeDao employeeDao;
    @Mock
    private FacilityDao facilityDao;
    @Mock
    private WorkdayDao workdayDao;

    private TeamServiceImpl service;

    private final UserDto ana = new UserDto(9, "Ana", "Ruiz", Role.EMPLOYEE, true);
    private final UserDto diego = new UserDto(10, "Diego", "López", Role.EMPLOYEE, true);
    private final FacilityDto gimnasio = new FacilityDto(5, "Gimnasio", OTHER, 20, null);

    private static WorkdayDto jornada(long userId, int hora) {
        return new WorkdayDto(userId, WorkdayType.FULL_TIME, LocalDate.of(2025, 1, 1), LocalDate.of(2027, 12, 31),
                LocalTime.of(hora, 0), EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.SATURDAY), userId);
    }

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(HOY.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        CoverageCalculator calculator = new CoverageCalculator(LocalTime.of(7, 0), LocalTime.of(22, 0), 8, 4);
        service = new TeamServiceImpl(teamDao, employeeDao, facilityDao, workdayDao, calculator, clock);

        lenient().when(employeeDao.getActiveWithoutTeam()).thenReturn(List.of(ana, diego));
        lenient().when(facilityDao.getAvailableFacilities()).thenReturn(List.of(gimnasio));
        lenient().when(workdayDao.getActiveOn(List.of(9L, 10L), HOY))
                .thenReturn(List.of(jornada(9, 7), jornada(10, 14)));
        lenient().when(workdayDao.getOverlapping(List.of(9L, 10L), HOY, HOY.plusDays(90)))
                .thenReturn(List.of(jornada(9, 7), jornada(10, 14)));
    }

    @Test
    void creaElEquipoYAsignaMiembrosEInstalaciones() throws ValidationException {
        when(teamDao.create("Gimnasio")).thenReturn(4L);

        long id = service.createTeam(new NewTeamDto("Gimnasio", List.of(9L, 10L, 9L), List.of(5L)));

        assertEquals(4L, id);
        verify(teamDao).assignMembers(4L, List.of(9L, 10L));
        verify(teamDao).assignFacilities(4L, List.of(5L));
    }

    @Test
    void elNombreEsObligatorio() {
        assertValidation("team.nameRequired", new NewTeamDto("   ", List.of(9L, 10L), List.of(5L)));
    }

    @Test
    void elNombreNoPuedeSerDemasiadoLargo() {
        assertValidation("team.nameTooLong", new NewTeamDto("x".repeat(101), List.of(9L, 10L), List.of(5L)));
    }

    @Test
    void elNombreNoPuedeEstarRepetido() {
        when(teamDao.existsByName("Socorristas")).thenReturn(true);

        assertValidation("team.nameDuplicated", new NewTeamDto("Socorristas", List.of(9L, 10L), List.of(5L)));
    }

    @Test
    void elNombreRepetidoEnLaInsercionTambienSeValida() {
        when(teamDao.create("Nuevo")).thenThrow(new DuplicateKeyException("uq_team_name"));

        assertValidation("team.nameDuplicated", new NewTeamDto("Nuevo", List.of(9L, 10L), List.of(5L)));
        verify(teamDao, never()).assignMembers(anyLong(), any());
    }

    @Test
    void necesitaAlMenosDosEmpleadosDistintos() {
        assertValidation("team.minMembers", new NewTeamDto("Nuevo", List.of(9L, 9L), List.of(5L)));
    }

    @Test
    void losEmpleadosDebenEstarDisponibles() {
        assertValidation("team.employeeNotAvailable", new NewTeamDto("Nuevo", List.of(9L, 2L), List.of(5L)));
    }

    @Test
    void necesitaAlMenosUnaInstalacion() {
        assertValidation("team.minFacilities", new NewTeamDto("Nuevo", List.of(9L, 10L), List.of()));
    }

    @Test
    void lasInstalacionesDebenEstarLibres() {
        assertValidation("team.facilityNotAvailable", new NewTeamDto("Nuevo", List.of(9L, 10L), List.of(1L)));
    }

    @Test
    void noSeCreaSiNoCubreElHorario() {
        when(workdayDao.getOverlapping(List.of(9L, 10L), HOY, HOY.plusDays(90))).thenReturn(List.of(jornada(9, 7)));

        assertValidation("team.notCoveredOn", new NewTeamDto("Nuevo", List.of(9L, 10L), List.of(5L)));
    }

    @Test
    void noSeCreaSiLaCoberturaSePierdeDentroDeLosProximos90Dias() {
        when(workdayDao.getOverlapping(List.of(9L, 10L), HOY, HOY.plusDays(90))).thenReturn(List.of(
                jornada(9, 7),
                new WorkdayDto(10L, WorkdayType.FULL_TIME, LocalDate.of(2025, 1, 1), LocalDate.of(2026, 12, 1),
                        LocalTime.of(14, 0), EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.SATURDAY), 10L)));

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.createTeam(new NewTeamDto("Nuevo", List.of(9L, 10L), List.of(5L))));

        assertEquals("team.notCoveredOn", error.getKey());
        assertEquals(LocalDate.of(2026, 12, 2), error.getArgs()[0]);
    }

    @Test
    void laCoberturaUsaLasJornadasVigentesHoy() {
        assertTrue(service.calculateCoverage(List.of(9L, 10L)).fullyCovered());
    }

    @Test
    void laCoberturaSinEmpleadosNoConsultaJornadas() {
        service.calculateCoverage(List.of());

        verify(workdayDao, never()).getActiveOn(any(), any());
    }

    @Test
    void listaEmpleadosDisponiblesConSuJornada() {
        List<EmployeeScheduleDto> empleados = service.listAvailableEmployees();

        assertEquals(2, empleados.size());
        assertEquals(ana, empleados.get(0).employee());
        assertEquals(LocalTime.of(7, 0), empleados.get(0).workdays().get(0).startHour());
        assertEquals(LocalTime.of(14, 0), empleados.get(1).workdays().get(0).startHour());
    }

    private static final LocalDate FIN_VENTANA = HOY.plusDays(90);
    private static final LocalDate INICIO_CONTRATO = LocalDate.of(2026, 1, 1);
    private static final LocalDate FIN_CONTRATO = LocalDate.of(2027, 12, 31);

    private final UserDto carlos = new UserDto(11, "Carlos", "Gil", Role.EMPLOYEE, true);
    private final UserDto raul = new UserDto(12, "Raul", "Mora", Role.EMPLOYEE, false);

    private static WorkdayDto contrato(long userId, int hora, LocalDate inicio, LocalDate fin) {
        return new WorkdayDto(userId, WorkdayType.FULL_TIME, inicio, fin, LocalTime.of(hora, 0),
                EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.SATURDAY), userId);
    }

    private static WorkdayDto nueva(int hora, LocalDate inicio, LocalDate fin) {
        return new WorkdayDto(null, WorkdayType.FULL_TIME, inicio, fin, LocalTime.of(hora, 0),
                EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.SATURDAY), null);
    }

    private void equipoConMiembros(UserDto... miembros) {
        when(teamDao.findById(1L)).thenReturn(Optional.of(new TeamDto(1L, "Mantenimiento", List.of(miembros), List.of())));
    }

    private LocalDate primerDiaSinCubrir(ValidationException error) {
        assertEquals("team.notCoveredOn", error.getKey());
        return (LocalDate) error.getArgs()[0];
    }

    @Test
    void sinElMiembroElEquipoSigueCubiertoDuranteLaVentana() {
        equipoConMiembros(ana, diego, carlos);
        when(workdayDao.getOverlapping(List.of(9L, 10L), HOY, FIN_VENTANA)).thenReturn(List.of(
                contrato(9, 7, INICIO_CONTRATO, FIN_CONTRATO), contrato(10, 14, INICIO_CONTRATO, FIN_CONTRATO)));

        assertDoesNotThrow(() -> service.checkCoverageWithout(1L, 11L));
    }

    @Test
    void sinElMiembroElEquipoNoCubreYaHoy() {
        equipoConMiembros(ana, diego);
        when(workdayDao.getOverlapping(List.of(9L), HOY, FIN_VENTANA))
                .thenReturn(List.of(contrato(9, 7, INICIO_CONTRATO, FIN_CONTRATO)));

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.checkCoverageWithout(1L, 10L));

        assertEquals(HOY, primerDiaSinCubrir(error));
    }

    @Test
    void sinElMiembroAvisaDelPrimerDiaFuturoSinCobertura() {
        equipoConMiembros(ana, diego, carlos);
        when(workdayDao.getOverlapping(List.of(9L, 10L), HOY, FIN_VENTANA)).thenReturn(List.of(
                contrato(9, 7, INICIO_CONTRATO, FIN_CONTRATO),
                contrato(10, 14, INICIO_CONTRATO, LocalDate.of(2026, 12, 1))));

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.checkCoverageWithout(1L, 11L));

        assertEquals(LocalDate.of(2026, 12, 2), primerDiaSinCubrir(error));
    }

    @Test
    void losMiembrosDesactivadosNoCuentanParaLaCobertura() {
        equipoConMiembros(ana, diego, raul);
        when(workdayDao.getOverlapping(List.of(9L), HOY, FIN_VENTANA))
                .thenReturn(List.of(contrato(9, 7, INICIO_CONTRATO, FIN_CONTRATO)));

        assertThrows(ValidationException.class, () -> service.checkCoverageWithout(1L, 10L));
    }

    @Test
    void comprobarLaCoberturaDeUnEquipoInexistenteEsUnError() {
        when(teamDao.findById(99L)).thenReturn(Optional.empty());

        assertThrows(IllegalStateException.class, () -> service.checkCoverageWithout(99L, 10L));
    }

    @Test
    void sustituirLaJornadaPorOtraQueSigueCubriendoEsValido() {
        equipoConMiembros(ana, diego);
        when(workdayDao.getOverlapping(List.of(9L), HOY, FIN_VENTANA))
                .thenReturn(List.of(contrato(9, 7, INICIO_CONTRATO, FIN_CONTRATO)));
        when(workdayDao.getOverlapping(10L, HOY, FIN_VENTANA))
                .thenReturn(List.of(contrato(10, 14, INICIO_CONTRATO, FIN_CONTRATO)));

        assertDoesNotThrow(() -> service.checkCoverageReplacing(1L, 10L, nueva(15, INICIO_CONTRATO, FIN_CONTRATO)));
    }

    @Test
    void sustituirLaJornadaPorOtraQueDejaHuecosEsInvalido() {
        equipoConMiembros(ana, diego);
        when(workdayDao.getOverlapping(List.of(9L), HOY, FIN_VENTANA))
                .thenReturn(List.of(contrato(9, 7, INICIO_CONTRATO, FIN_CONTRATO)));
        when(workdayDao.getOverlapping(10L, HOY, FIN_VENTANA))
                .thenReturn(List.of(contrato(10, 14, INICIO_CONTRATO, FIN_CONTRATO)));

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.checkCoverageReplacing(1L, 10L, nueva(8, INICIO_CONTRATO, FIN_CONTRATO)));

        assertEquals(HOY, primerDiaSinCubrir(error));
    }

    @Test
    void sustituirPorUnaJornadaQueTerminaAntesDejaHuecoTrasElFinDeContrato() {
        equipoConMiembros(ana, diego);
        when(workdayDao.getOverlapping(List.of(9L), HOY, FIN_VENTANA))
                .thenReturn(List.of(contrato(9, 7, INICIO_CONTRATO, FIN_CONTRATO)));
        when(workdayDao.getOverlapping(10L, HOY, FIN_VENTANA))
                .thenReturn(List.of(contrato(10, 14, INICIO_CONTRATO, FIN_CONTRATO)));

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.checkCoverageReplacing(1L, 10L, nueva(14, INICIO_CONTRATO, LocalDate.of(2026, 11, 30))));

        assertEquals(LocalDate.of(2026, 12, 1), primerDiaSinCubrir(error));
    }

    @Test
    void sustituirConservaLasJornadasDelEmpleadoQueNoSolapanConLaNueva() {
        equipoConMiembros(ana, diego);
        when(workdayDao.getOverlapping(List.of(9L), HOY, FIN_VENTANA))
                .thenReturn(List.of(contrato(9, 7, INICIO_CONTRATO, FIN_CONTRATO)));
        when(workdayDao.getOverlapping(10L, HOY, FIN_VENTANA))
                .thenReturn(List.of(contrato(10, 14, INICIO_CONTRATO, LocalDate.of(2026, 12, 31))));

        assertDoesNotThrow(() -> service.checkCoverageReplacing(
                1L, 10L, nueva(14, LocalDate.of(2027, 1, 1), FIN_CONTRATO)));
    }

    @Test
    void sustituirTampocoCuentaLasJornadasDeLosMiembrosDesactivados() {
        equipoConMiembros(ana, diego, raul);
        when(workdayDao.getOverlapping(List.of(9L), HOY, FIN_VENTANA))
                .thenReturn(List.of(contrato(9, 7, INICIO_CONTRATO, FIN_CONTRATO)));
        when(workdayDao.getOverlapping(10L, HOY, FIN_VENTANA)).thenReturn(List.of());

        assertThrows(ValidationException.class,
                () -> service.checkCoverageReplacing(1L, 10L, nueva(8, INICIO_CONTRATO, FIN_CONTRATO)));
    }

    @Test
    void quitarUnaJornadaCuyasHorasCubreOtroMiembroEsValido() {
        equipoConMiembros(ana, diego, carlos);
        when(workdayDao.getOverlapping(List.of(9L, 11L), HOY, FIN_VENTANA)).thenReturn(List.of(
                contrato(9, 7, INICIO_CONTRATO, FIN_CONTRATO),
                contrato(11, 14, INICIO_CONTRATO, FIN_CONTRATO)));
        when(workdayDao.getOverlapping(10L, HOY, FIN_VENTANA))
                .thenReturn(List.of(contratoConId(102, 10, 14, INICIO_CONTRATO, FIN_CONTRATO)));

        assertDoesNotThrow(() -> service.checkCoverageWithoutWorkday(1L, 10L, 102L));
    }

    @Test
    void quitarUnaJornadaConservaLasDemasDelEmpleadoYDetectaElHuecoQueDeja() {
        equipoConMiembros(ana, diego);
        when(workdayDao.getOverlapping(List.of(9L), HOY, FIN_VENTANA))
                .thenReturn(List.of(contrato(9, 7, INICIO_CONTRATO, FIN_CONTRATO)));
        when(workdayDao.getOverlapping(10L, HOY, FIN_VENTANA)).thenReturn(List.of(
                contratoConId(101, 10, 14, INICIO_CONTRATO, LocalDate.of(2026, 12, 31)),
                contratoConId(102, 10, 14, LocalDate.of(2027, 1, 1), FIN_CONTRATO)));

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.checkCoverageWithoutWorkday(1L, 10L, 102L));

        assertEquals(LocalDate.of(2027, 1, 1), primerDiaSinCubrir(error));
    }

    @Test
    void quitarLaUnicaJornadaQueCubreLasHorasDelEquipoEsInvalido() {
        equipoConMiembros(ana, diego);
        when(workdayDao.getOverlapping(List.of(9L), HOY, FIN_VENTANA))
                .thenReturn(List.of(contrato(9, 7, INICIO_CONTRATO, FIN_CONTRATO)));
        when(workdayDao.getOverlapping(10L, HOY, FIN_VENTANA))
                .thenReturn(List.of(contratoConId(102, 10, 14, INICIO_CONTRATO, FIN_CONTRATO)));

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.checkCoverageWithoutWorkday(1L, 10L, 102L));

        assertEquals("team.notCoveredOn", error.getKey());
    }

    @Test
    void quitarUnaJornadaTampocoCuentaLasJornadasDeLosMiembrosDesactivados() {
        equipoConMiembros(ana, diego, raul);
        when(workdayDao.getOverlapping(List.of(9L), HOY, FIN_VENTANA))
                .thenReturn(List.of(contrato(9, 7, INICIO_CONTRATO, FIN_CONTRATO)));
        when(workdayDao.getOverlapping(10L, HOY, FIN_VENTANA))
                .thenReturn(List.of(contratoConId(102, 10, 14, INICIO_CONTRATO, FIN_CONTRATO)));

        assertThrows(ValidationException.class, () -> service.checkCoverageWithoutWorkday(1L, 10L, 102L));
    }

    private static WorkdayDto contratoConId(long id, long userId, int hora, LocalDate inicio, LocalDate fin) {
        return new WorkdayDto(id, WorkdayType.FULL_TIME, inicio, fin, LocalTime.of(hora, 0),
                EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.SATURDAY), userId);
    }

    private void assertValidation(String key, NewTeamDto team) {
        ValidationException e = assertThrows(ValidationException.class, () -> service.createTeam(team));
        assertEquals(key, e.getKey());
        verify(teamDao, never()).assignFacilities(anyLong(), any());
        if (!key.equals("team.nameDuplicated")) {
            verify(teamDao, never()).create(anyString());
        }
    }
}
