package giis.ips.controller.course;

import giis.ips.config.WebConfig;
import giis.ips.controller.RestExceptionHandler;
import giis.ips.controller.profile.ProfileController;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.course.CourseSchedule;
import giis.ips.domain.model.course.SeatAvailability;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.security.ProfileSession;
import giis.ips.security.LoginInterceptor;
import giis.ips.security.LoginSettings;
import giis.ips.security.RoleInterceptor;
import giis.ips.service.course.CourseService;
import giis.ips.service.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {CourseRestController.class, ProfileController.class})
@Import({WebConfig.class, RoleInterceptor.class, LoginInterceptor.class, LoginSettings.class, ProfileSession.class, RestExceptionHandler.class})
class CourseRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private CourseService courseService;

    private final UserDto admin = new UserDto(1, "Laura", "García López", true);
    private final UserDto empleado = new UserDto(2, "Carlos", "Martínez Ruiz", true);

    @BeforeEach
    void setUp() throws Exception {
        when(userService.listActiveUsers()).thenReturn(List.of(admin, empleado));
        when(userService.changeToUser(1)).thenReturn(admin);
        when(userService.getRoles(1)).thenReturn(Set.of(Role.ADMIN));
        when(userService.changeToUser(2)).thenReturn(empleado);
        when(userService.getRoles(2)).thenReturn(Set.of(Role.EMPLOYEE));
    }

    private MockHttpServletRequestBuilder consulta() {
        return get("/api/courses/available-seats")
                .param("facilityId", "4")
                .param("startDate", "2026-11-02")
                .param("endDate", "2026-12-18")
                .param("startTime", "17:00")
                .param("durationMin", "60")
                .param("days", "MONDAY", "WEDNESDAY");
    }

    private MockHttpSession sesionDe(String userId) throws Exception {
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/profile/change").param("userId", userId).session(session));
        return session;
    }

    @Test
    void devuelveLasPlazasDisponiblesDelHorario() throws Exception {
        CourseSchedule horario = new CourseSchedule(LocalDate.of(2026, 11, 2), LocalDate.of(2026, 12, 18),
                LocalTime.of(17, 0), 60, EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY));
        when(courseService.availableSeats(4, horario)).thenReturn(new SeatAvailability(40, 15, List.of("Aquagym")));

        mockMvc.perform(consulta().session(sesionDe("1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.facilityCapacity").value(40))
                .andExpect(jsonPath("$.available").value(15))
                .andExpect(jsonPath("$.overlapping[0]").value("Aquagym"));
    }

    @Test
    void unHorarioSinSentidoEsUnaPeticionIncorrecta() throws Exception {
        when(courseService.availableSeats(anyLong(), any())).thenThrow(new ValidationException("course.invalidDates"));

        mockMvc.perform(consulta().session(sesionDe("1")).header("Accept-Language", "es"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void faltandoUnParametroEsUnaPeticionIncorrecta() throws Exception {
        mockMvc.perform(get("/api/courses/available-seats").param("facilityId", "4").session(sesionDe("1")))
                .andExpect(status().isBadRequest());

        verify(courseService, never()).availableSeats(anyLong(), any());
    }

    @Test
    void soloElAdminPuedeConsultarlo() throws Exception {
        mockMvc.perform(consulta().session(sesionDe("2")))
                .andExpect(status().isForbidden());

        verify(courseService, never()).availableSeats(anyLong(), any());
    }
}
