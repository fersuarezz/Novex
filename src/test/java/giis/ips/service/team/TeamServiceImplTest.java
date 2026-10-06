package giis.ips.service.team;

import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.facility.FacilityType;
import giis.ips.domain.model.team.EmployeeScheduleDto;
import giis.ips.domain.model.team.NewTeamDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.domain.model.workday.WorkdayDto;
import giis.ips.domain.model.workday.WorkdayType;
import giis.ips.service.facility.FacilityDao;
import giis.ips.service.user.UserDao;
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

    private static final LocalDate HOY = LocalDate.of(2026, 10, 4);

    @Mock
    private TeamDao teamDao;
    @Mock
    private UserDao userDao;
    @Mock
    private FacilityDao facilityDao;
    @Mock
    private WorkdayDao workdayDao;

    private TeamServiceImpl service;

    private final UserDto ana = new UserDto(9, "Ana", "Ruiz", Role.EMPLOYEE, true);
    private final UserDto diego = new UserDto(10, "Diego", "López", Role.EMPLOYEE, true);
    private final FacilityDto gimnasio = new FacilityDto(5, "Gimnasio", FacilityType.OTHER);

    private static WorkdayDto jornada(long userId, int hora) {
        return new WorkdayDto(userId, userId, WorkdayType.FULL_TIME, LocalDate.of(2025, 1, 1), null,
                LocalTime.of(hora, 0), EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.SATURDAY));
    }

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(HOY.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        CoverageCalculator calculator = new CoverageCalculator(LocalTime.of(7, 0), LocalTime.of(22, 0), 8, 4);
        service = new TeamServiceImpl(teamDao, userDao, facilityDao, workdayDao, calculator, clock);

        lenient().when(userDao.getActiveEmployeesWithoutTeam()).thenReturn(List.of(ana, diego));
        lenient().when(facilityDao.getAvailableFacilities()).thenReturn(List.of(gimnasio));
        lenient().when(workdayDao.getActiveOn(List.of(9L, 10L), HOY))
                .thenReturn(List.of(jornada(9, 7), jornada(10, 14)));
    }

    @Test
    void creaElEquipoYAsignaMiembrosEInstalaciones() throws ValidationException {
        when(teamDao.create("Equipo Centro")).thenReturn(4L);

        long id = service.createTeam(new NewTeamDto("  Equipo Centro ", List.of(9L, 10L, 9L), List.of(5L)));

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
        when(workdayDao.getActiveOn(List.of(9L, 10L), HOY)).thenReturn(List.of(jornada(9, 7)));

        assertValidation("team.notCovered", new NewTeamDto("Nuevo", List.of(9L, 10L), List.of(5L)));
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

    private void assertValidation(String key, NewTeamDto team) {
        ValidationException e = assertThrows(ValidationException.class, () -> service.createTeam(team));
        assertEquals(key, e.getKey());
        verify(teamDao, never()).assignFacilities(anyLong(), any());
        if (!key.equals("team.nameDuplicated")) {
            verify(teamDao, never()).create(anyString());
        }
    }
}
