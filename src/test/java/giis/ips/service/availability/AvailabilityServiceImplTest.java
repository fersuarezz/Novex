package giis.ips.service.availability;

import giis.ips.config.ClubSchedule;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.absence.AbsenceDto;
import giis.ips.domain.model.availability.*;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.facility.FacilityType;
import giis.ips.domain.model.team.TeamDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.domain.model.workday.WorkdayDto;
import giis.ips.domain.model.workday.WorkdayType;
import giis.ips.service.absence.AbsenceRequestDao;
import giis.ips.service.facility.FacilityDao;
import giis.ips.service.team.TeamDao;
import giis.ips.service.user.UserDao;
import giis.ips.service.workday.WorkdayDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AvailabilityServiceImplTest {

    @Mock UserDao userDao;
    @Mock TeamDao teamDao;
    @Mock FacilityDao facilityDao;
    @Mock WorkdayDao workdayDao;
    @Mock AbsenceRequestDao absenceRequestDao;

    AvailabilityService availabilityService;

    static final LocalDateTime MONDAY_10 = LocalDateTime.of(2026, 10, 5, 10, 0);
    static final LocalDate DATE = MONDAY_10.toLocalDate();

    static final UserDto ANA = new UserDto(1, "Ana", "Pérez", Role.EMPLOYEE, true, 1L);
    static final UserDto LUIS = new UserDto(2, "Luis", "Gil", Role.EMPLOYEE, true, 1L);
    static final UserDto EVA_WITHOUT_TEAM = new UserDto(3, "Eva", "Ruiz", Role.EMPLOYEE, true, null);

    // L-V de 8:00 a 16:00
    static final WorkdayDto ANA_WORKDAY = new WorkdayDto(1L, WorkdayType.FULL_TIME, LocalDate.of(2026, 1, 1), null, LocalTime.of(8, 0), Set.of(DayOfWeek.MONDAY,DayOfWeek.TUESDAY,DayOfWeek.THURSDAY),1L);
    static final WorkdayDto LUIS_WORKDAY = new WorkdayDto(2L, WorkdayType.FULL_TIME, LocalDate.of(2026, 1, 1), null, LocalTime.of(8, 0),  Set.of(DayOfWeek.MONDAY,DayOfWeek.TUESDAY,DayOfWeek.THURSDAY),2L);

    static final TeamDto MAINTENANCE_TEAM = new TeamDto(1, "Mantenimiento",null,null);

    @BeforeEach
    void setUp() {
        ClubSchedule clubSchedule = new ClubSchedule(LocalTime.of(7, 0), LocalTime.of(22, 0), 8, 4);
        availabilityService = new AvailabilityServiceImpl(userDao, teamDao, facilityDao, workdayDao, absenceRequestDao, clubSchedule);
    }

    /** Datos del día completo, usados por las vistas de equipos e instalaciones. Luis está de ausencia. */
    private void stubDaySnapshot() {
        when(userDao.getAllActive()).thenReturn(List.of(ANA, LUIS, EVA_WITHOUT_TEAM));
        when(workdayDao.getActiveOn(DATE)).thenReturn(List.of(ANA_WORKDAY, LUIS_WORKDAY));
        when(absenceRequestDao.findApprovedCovering(DATE)).thenReturn(List.of(new AbsenceDto(2, DATE, 3)));
    }

    // --- Equipos e instalaciones ---

    @Test
    void getAvailabilityByTeamsGroupsEmployeesWithTheirStatus() {
        stubDaySnapshot();
        when(teamDao.getAll()).thenReturn(List.of(MAINTENANCE_TEAM));

        List<TeamAvailabilityDto> result = availabilityService.getAvailabilityByTeams(MONDAY_10);

        assertEquals(1, result.size());
        List<EmployeeStatusDto> employees = result.get(0).employees();
        assertEquals(2, employees.size());   // Eva no tiene equipo
        assertEquals(EmployeeStatus.AVAILABLE, employees.get(0).status());
        assertEquals(EmployeeStatus.ON_ABSENCE, employees.get(1).status());
    }

    @Test
    void getAvailabilityByTeamsReturnsEmptyListForTeamWithoutEmployees() {
        stubDaySnapshot();
        when(teamDao.getAll()).thenReturn(List.of(MAINTENANCE_TEAM, new TeamDto(2, "Socorristas",null,null)));

        List<TeamAvailabilityDto> result = availabilityService.getAvailabilityByTeams(MONDAY_10);

        assertTrue(result.get(1).employees().isEmpty());
    }

    @Test
    void getAvailabilityByFacilitiesUsesTheTeamOfEachFacility() {
        stubDaySnapshot();
        when(facilityDao.getAll()).thenReturn(List.of(
                new FacilityDto(10, "Piscina", FacilityType.POOL, 1L),
                new FacilityDto(11, "Pista",FacilityType.OTHER, null)));

        List<FacilityAvailabilityDto> result = availabilityService.getAvailabilityByFacilities(MONDAY_10);

        assertEquals(2, result.get(0).employees().size());
        assertTrue(result.get(1).employees().isEmpty());   // instalación sin equipo
    }

    // --- Detalle de un empleado ---

    @Test
    void getEmployeeDetailReturnsStatusAndTeamName() throws NotFoundException {
        when(userDao.getById(1)).thenReturn(Optional.of(ANA));
        when(workdayDao.getActiveOn(List.of(1L),DATE)).thenReturn(List.of(ANA_WORKDAY));
        when(absenceRequestDao.hasApprovedCovering(1, DATE)).thenReturn(false);
        when(teamDao.findById(1)).thenReturn(Optional.of(MAINTENANCE_TEAM));

        EmployeeDetailDto detail = availabilityService.getEmployeeDetail(1, MONDAY_10);

        assertEquals(ANA, detail.user());
        assertEquals("Mantenimiento", detail.teamName());
        assertEquals(EmployeeStatus.AVAILABLE, detail.status());
    }

    @Test
    void getEmployeeDetailOnAbsence() throws NotFoundException {
        when(userDao.getById(2)).thenReturn(Optional.of(LUIS));
        when(workdayDao.getActiveOn( List.of(2L),DATE)).thenReturn(List.of(LUIS_WORKDAY));
        when(absenceRequestDao.hasApprovedCovering(2, DATE)).thenReturn(true);
        when(teamDao.findById(1)).thenReturn(Optional.of(MAINTENANCE_TEAM));

        assertEquals(EmployeeStatus.ON_ABSENCE, availabilityService.getEmployeeDetail(2, MONDAY_10).status());
    }

    @Test
    void getEmployeeDetailWithoutTeamHasNullTeamName() throws NotFoundException {
        when(userDao.getById(3)).thenReturn(Optional.of(EVA_WITHOUT_TEAM));
        when(workdayDao.getActiveOn(List.of(3L),DATE)).thenReturn(List.of());
        when(absenceRequestDao.hasApprovedCovering(3, DATE)).thenReturn(false);

        EmployeeDetailDto detail = availabilityService.getEmployeeDetail(3, MONDAY_10);

        assertNull(detail.teamName());
        assertEquals(EmployeeStatus.NOT_WORKING, detail.status());   // sin jornada vigente
    }

    @Test
    void getEmployeeDetailFailsForUnknownEmployee() {
        when(userDao.getById(99)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> availabilityService.getEmployeeDetail(99, MONDAY_10));
    }

    @Test
    void getEmployeeDetailFailsForInactiveEmployee() {
        UserDto inactiveEmployee = new UserDto(4, "Raúl", "Díaz", Role.EMPLOYEE, false, 1L);
        when(userDao.getById(4)).thenReturn(Optional.of(inactiveEmployee));

        assertThrows(NotFoundException.class, () -> availabilityService.getEmployeeDetail(4, MONDAY_10));
    }
}
