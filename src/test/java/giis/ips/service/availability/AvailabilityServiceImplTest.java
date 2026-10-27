package giis.ips.service.availability;

import giis.ips.config.ClubHours;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.absence.AbsenceRequestDto;
import giis.ips.domain.model.absence.AbsenceStatus;
import giis.ips.domain.model.absence.AbsenceType;
import giis.ips.domain.model.availability.*;
import giis.ips.domain.model.employee.EmployeeDto;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.facility.BookType;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.team.TeamDto;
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
    private static final FacilityTypeDto OTHER = new FacilityTypeDto("OTHER", BookType.NONE);
    private static final FacilityTypeDto POOL = new FacilityTypeDto("POOL", BookType.NONE);

    @Mock UserDao userDao;
    @Mock TeamDao teamDao;
    @Mock FacilityDao facilityDao;
    @Mock WorkdayDao workdayDao;
    @Mock AbsenceRequestDao absenceRequestDao;

    AvailabilityService availabilityService;

    static final LocalDateTime MONDAY_10 = LocalDateTime.of(2026, 10, 5, 10, 0);
    static final LocalDate DATE = MONDAY_10.toLocalDate();

    static final EmployeeDto ANA = new EmployeeDto(1, "11111111H", "Ana", "Pérez", "ana@example.com", null, 1L);
    static final EmployeeDto LUIS = new EmployeeDto(2, "22222222J", "Luis", "Gil", "luis@example.com", null, 1L);
    static final EmployeeDto EVA_WITHOUT_TEAM = new EmployeeDto(3, "33333333P", "Eva", "Ruiz", "eva@example.com", null, null);


    // L-V de 8:00 a 16:00
    static final WorkdayDto ANA_WORKDAY = new WorkdayDto(1L, WorkdayType.FULL_TIME, LocalDate.of(2026, 1, 1), null, LocalTime.of(8, 0), Set.of(DayOfWeek.MONDAY,DayOfWeek.TUESDAY,DayOfWeek.THURSDAY),1L);
    static final WorkdayDto LUIS_WORKDAY = new WorkdayDto(2L, WorkdayType.FULL_TIME, LocalDate.of(2026, 1, 1), null, LocalTime.of(8, 0),  Set.of(DayOfWeek.MONDAY,DayOfWeek.TUESDAY,DayOfWeek.THURSDAY),2L);

    static final TeamDto MAINTENANCE_TEAM = new TeamDto(1, "Mantenimiento",null,null);

    @BeforeEach
    void setUp() {
        ClubHours clubHours = new ClubHours(LocalTime.of(7, 0), LocalTime.of(22, 0));
        availabilityService = new AvailabilityServiceImpl(userDao, teamDao, facilityDao, workdayDao, absenceRequestDao, clubHours);
    }

    /** Datos del día completo, usados por las vistas de equipos e instalaciones. Luis está de ausencia. */
    private void stubDaySnapshot() {
        when(userDao.getAllActiveEmployees()).thenReturn(List.of(ANA, LUIS, EVA_WITHOUT_TEAM));
        when(workdayDao.getActiveOn(DATE)).thenReturn(List.of(ANA_WORKDAY, LUIS_WORKDAY));
        when(absenceRequestDao.findApprovedCovering(DATE)).thenReturn(List.of(approvedAbsence(2L, DATE, DATE.plusDays(2))));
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
                new FacilityDto(10, "Piscina", POOL, 20, 1L),
                new FacilityDto(11, "Pista", OTHER, 20, null)));

        List<FacilityAvailabilityDto> result = availabilityService.getAvailabilityByFacilities(MONDAY_10);

        assertEquals(2, result.get(0).employees().size());
        assertTrue(result.get(1).employees().isEmpty());   // instalación sin equipo
    }

    // --- Detalle de un empleado ---

    @Test
    void getEmployeeDetailReturnsStatusAndTeamName() throws NotFoundException {
        when(userDao.getActiveEmployeeById(1)).thenReturn(Optional.of(ANA));
        when(workdayDao.getActiveOn(List.of(1L),DATE)).thenReturn(List.of(ANA_WORKDAY));
        when(absenceRequestDao.hasApprovedCovering(1, DATE)).thenReturn(false);
        when(teamDao.findById(1)).thenReturn(Optional.of(MAINTENANCE_TEAM));

        EmployeeDetailDto detail = availabilityService.getEmployeeDetail(1, MONDAY_10);

        assertEquals(ANA, detail.employee());
        assertEquals("Mantenimiento", detail.teamName());
        assertEquals(EmployeeStatus.AVAILABLE, detail.status());
    }

    @Test
    void getEmployeeDetailOnAbsence() throws NotFoundException {
        when(userDao.getActiveEmployeeById(2)).thenReturn(Optional.of(LUIS));
        when(workdayDao.getActiveOn( List.of(2L),DATE)).thenReturn(List.of(LUIS_WORKDAY));
        when(absenceRequestDao.hasApprovedCovering(2, DATE)).thenReturn(true);
        when(teamDao.findById(1)).thenReturn(Optional.of(MAINTENANCE_TEAM));

        assertEquals(EmployeeStatus.ON_ABSENCE, availabilityService.getEmployeeDetail(2, MONDAY_10).status());
    }

    @Test
    void getEmployeeDetailWithoutTeamHasNullTeamName() throws NotFoundException {
        when(userDao.getActiveEmployeeById(3)).thenReturn(Optional.of(EVA_WITHOUT_TEAM));
        when(workdayDao.getActiveOn(List.of(3L),DATE)).thenReturn(List.of());
        when(absenceRequestDao.hasApprovedCovering(3, DATE)).thenReturn(false);

        EmployeeDetailDto detail = availabilityService.getEmployeeDetail(3, MONDAY_10);

        assertNull(detail.teamName());
        assertEquals(EmployeeStatus.NOT_WORKING, detail.status());   // sin jornada vigente
    }

    @Test
    void getEmployeeDetailFailsForUnknownEmployee() {
        when(userDao.getActiveEmployeeById(99)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> availabilityService.getEmployeeDetail(99, MONDAY_10));
    }

    @Test
    void getEmployeeDetailWithDeletedTeamHasNullTeamName() throws NotFoundException {
        when(userDao.getActiveEmployeeById(1)).thenReturn(Optional.of(ANA));
        when(workdayDao.getActiveOn(List.of(1L), DATE)).thenReturn(List.of(ANA_WORKDAY));
        when(absenceRequestDao.hasApprovedCovering(1, DATE)).thenReturn(false);
        when(teamDao.findById(1)).thenReturn(Optional.empty());

        assertNull(availabilityService.getEmployeeDetail(1, MONDAY_10).teamName());
    }

    @Test
    void getEmployeeDetailOutsideShiftIsNotWorking() throws NotFoundException {
        LocalDateTime monday17 = MONDAY_10.withHour(17);
        when(userDao.getActiveEmployeeById(1)).thenReturn(Optional.of(ANA));
        when(workdayDao.getActiveOn(List.of(1L), DATE)).thenReturn(List.of(ANA_WORKDAY));
        when(absenceRequestDao.hasApprovedCovering(1, DATE)).thenReturn(false);
        when(teamDao.findById(1)).thenReturn(Optional.of(MAINTENANCE_TEAM));

        assertEquals(EmployeeStatus.NOT_WORKING, availabilityService.getEmployeeDetail(1, monday17).status());
    }

    // --- Varios equipos ---

    @Test
    void getAvailabilityByTeamsPutsEachEmployeeInItsOwnTeam() {
        EmployeeDto pablo = new EmployeeDto(4, "44444444A", "Pablo", "Navarro", "pablo@example.com", null, 2L);
        when(userDao.getAllActiveEmployees()).thenReturn(List.of(ANA, pablo));
        when(workdayDao.getActiveOn(DATE)).thenReturn(List.of(ANA_WORKDAY));
        when(absenceRequestDao.findApprovedCovering(DATE)).thenReturn(List.of());
        when(teamDao.getAll()).thenReturn(List.of(MAINTENANCE_TEAM, new TeamDto(2, "Socorristas", null, null)));

        List<TeamAvailabilityDto> result = availabilityService.getAvailabilityByTeams(MONDAY_10);

        assertEquals(List.of(ANA), result.get(0).employees().stream().map(EmployeeStatusDto::employee).toList());
        assertEquals(List.of(pablo), result.get(1).employees().stream().map(EmployeeStatusDto::employee).toList());
        assertEquals(EmployeeStatus.NOT_WORKING, result.get(1).employees().get(0).status());   // sin jornada
    }

    @Test
    void getAvailabilityByTeamsCountsOnlyAvailableEmployees() {
        stubDaySnapshot();
        when(teamDao.getAll()).thenReturn(List.of(MAINTENANCE_TEAM));

        assertEquals(1, availabilityService.getAvailabilityByTeams(MONDAY_10).get(0).availableCount());   // Luis está ausente
    }

    @Test
    void getAvailabilityByFacilitiesWithTeamWithoutEmployeesReturnsEmptyList() {
        stubDaySnapshot();
        when(facilityDao.getAll()).thenReturn(List.of(new FacilityDto(12, "Gimnasio", OTHER, 20, 2L)));

        assertTrue(availabilityService.getAvailabilityByFacilities(MONDAY_10).get(0).employees().isEmpty());
    }

    @Test
    void getAvailabilityByTeamsWhenClubIsClosedNobodyIsAvailable() {
        LocalDateTime sunday10 = LocalDateTime.of(2026, 10, 4, 10, 0);
        LocalDate sunday = sunday10.toLocalDate();
        when(userDao.getAllActiveEmployees()).thenReturn(List.of(ANA, LUIS));
        when(workdayDao.getActiveOn(sunday)).thenReturn(List.of(ANA_WORKDAY, LUIS_WORKDAY));
        when(absenceRequestDao.findApprovedCovering(sunday)).thenReturn(List.of());
        when(teamDao.getAll()).thenReturn(List.of(MAINTENANCE_TEAM));

        assertEquals(0, availabilityService.getAvailabilityByTeams(sunday10).get(0).availableCount());
    }

    private static AbsenceRequestDto approvedAbsence(long userId, LocalDate start, LocalDate end) {
        int days = (int) start.datesUntil(end.plusDays(1)).count();
        return new AbsenceRequestDto(null, AbsenceType.VACATION, start, end, days,
                AbsenceStatus.APPROVED, null, null, null, userId, 1L);
    }
}
