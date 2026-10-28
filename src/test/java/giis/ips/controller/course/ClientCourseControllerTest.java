package giis.ips.controller.course;

import giis.ips.config.ClockConfig;
import giis.ips.config.WebConfig;
import giis.ips.controller.profile.ProfileController;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.course.ClientCourseDto;
import giis.ips.domain.model.course.CourseDto;
import giis.ips.domain.model.course.CourseSchedule;
import giis.ips.domain.model.course.SubscriptionStatus;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.security.ProfileSession;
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

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(controllers = {ClientCourseController.class, ProfileController.class})
@Import({WebConfig.class, RoleInterceptor.class, ProfileSession.class, ClockConfig.class})
class ClientCourseControllerTest {

    private static final long CLIENT_ID = 3L;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private CourseService courseService;

    private final UserDto admin = new UserDto(1, "Laura", "García López", Role.ADMIN, true);
    private final UserDto cliente = new UserDto(CLIENT_ID, "Sergio", "Ramos Iglesias", Role.CLIENT, true);

    private MockHttpSession sesionCliente;

    @BeforeEach
    void setUp() throws Exception {
        when(userService.listActiveUsers()).thenReturn(List.of(admin, cliente));
        when(userService.changeToUser(1)).thenReturn(admin);
        when(userService.changeToUser(CLIENT_ID)).thenReturn(cliente);

        sesionCliente = new MockHttpSession();
        mockMvc.perform(post("/profile/change").param("userId", String.valueOf(CLIENT_ID)).session(sesionCliente))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void elClienteVeSusCursosYLosDisponiblesSinRepetirLosSuyos() throws Exception {
        CourseDto suyo = curso(1, "Natación");
        CourseDto libre = curso(2, "Pádel");
        when(courseService.listMine(CLIENT_ID)).thenReturn(List.of(new ClientCourseDto(suyo, SubscriptionStatus.ACTIVE, null)));
        when(courseService.listOpenCourses()).thenReturn(List.of(suyo, libre));

        mockMvc.perform(get("/my-courses").session(sesionCliente))
                .andExpect(status().isOk())
                .andExpect(view().name("courses/mine"))
                .andExpect(model().attribute("available", List.of(libre)))
                .andExpect(model().attributeExists("mine", "today", "days"));
    }

    @Test
    void elAdminNoPuedeInscribirse() throws Exception {
        mockMvc.perform(get("/my-courses")).andExpect(status().isForbidden());
        mockMvc.perform(post("/my-courses/1/enroll")).andExpect(status().isForbidden());
        mockMvc.perform(post("/my-courses/1/unsubscribe")).andExpect(status().isForbidden());

        verify(courseService, never()).enroll(anyLong(), anyLong());
        verify(courseService, never()).unsubscribe(anyLong(), anyLong());
    }

    @Test
    void inscribirseConPlazaAvisaDeQueTienePlaza() throws Exception {
        when(courseService.enroll(1, CLIENT_ID)).thenReturn(SubscriptionStatus.ACTIVE);

        mockMvc.perform(post("/my-courses/1/enroll").session(sesionCliente).header("Accept-Language", "es"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/my-courses"))
                .andExpect(flash().attribute("mensajeOk", "Te has inscrito en el curso"));
    }

    @Test
    void inscribirseEnUnCursoCompletoAvisaDeLaListaDeEspera() throws Exception {
        when(courseService.enroll(1, CLIENT_ID)).thenReturn(SubscriptionStatus.WAITLIST);

        mockMvc.perform(post("/my-courses/1/enroll").session(sesionCliente).header("Accept-Language", "es"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("mensajeOk",
                        "El curso está completo: estás en la lista de espera y entrarás si queda una plaza libre"));
    }

    @Test
    void siNoPuedeInscribirseVuelveConElMotivo() throws Exception {
        when(courseService.enroll(1, CLIENT_ID)).thenThrow(new ValidationException("course.alreadySubscribed"));

        mockMvc.perform(post("/my-courses/1/enroll").session(sesionCliente).header("Accept-Language", "es"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/my-courses"))
                .andExpect(flash().attributeExists("error"))
                .andExpect(flash().attributeCount(1));
    }

    @Test
    void darseDeBajaAvisaYVuelveALaPagina() throws Exception {
        mockMvc.perform(post("/my-courses/1/unsubscribe").session(sesionCliente).header("Accept-Language", "es"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/my-courses"))
                .andExpect(flash().attribute("mensajeOk", "Te has dado de baja del curso"));

        verify(courseService).unsubscribe(1, CLIENT_ID);
    }

    @Test
    void siNoPuedeDarseDeBajaVuelveConElMotivo() throws Exception {
        doThrow(new ValidationException("course.notSubscribed")).when(courseService).unsubscribe(1, CLIENT_ID);

        mockMvc.perform(post("/my-courses/1/unsubscribe").session(sesionCliente))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("error"))
                .andExpect(flash().attributeCount(1));
    }

    private CourseDto curso(long id, String nombre) {
        CourseSchedule schedule = new CourseSchedule(LocalDate.of(2026, 11, 2), LocalDate.of(2026, 12, 18),
                LocalTime.of(17, 0), 60, Set.of(DayOfWeek.MONDAY));
        return new CourseDto(id, nombre, schedule, 10, 2L, "Piscina", 5L, "Ana Pérez", 3, 0);
    }
}
