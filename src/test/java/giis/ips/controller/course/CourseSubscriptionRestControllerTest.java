package giis.ips.controller.course;

import giis.ips.config.WebConfig;
import giis.ips.controller.RestExceptionHandler;
import giis.ips.controller.profile.ProfileController;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.course.SubscriptionStatus;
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

import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {CourseSubscriptionRestController.class, ProfileController.class})
@Import({WebConfig.class, RoleInterceptor.class, LoginInterceptor.class, LoginSettings.class, ProfileSession.class, RestExceptionHandler.class})
class CourseSubscriptionRestControllerTest {

    private static final long CLIENT_ID = 3L;
    private static final String SUBSCRIPTIONS = "/api/courses/1/subscriptions";
    private static final String MINE = SUBSCRIPTIONS + "/mine";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private CourseService courseService;

    private final UserDto admin = new UserDto(1, "Laura", "García López", true);
    private final UserDto cliente = new UserDto(CLIENT_ID, "Sergio", "Ramos Iglesias", true);

    private MockHttpSession sesionCliente;

    @BeforeEach
    void setUp() throws Exception {
        when(userService.listActiveUsers()).thenReturn(List.of(admin, cliente));
        when(userService.changeToUser(1)).thenReturn(admin);
        when(userService.getRoles(1)).thenReturn(Set.of(Role.ADMIN));
        when(userService.changeToUser(CLIENT_ID)).thenReturn(cliente);
        when(userService.getRoles(CLIENT_ID)).thenReturn(Set.of(Role.CLIENT));

        sesionCliente = sesionDe(CLIENT_ID);
    }

    private MockHttpSession sesionDe(long userId) throws Exception {
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/profile/change").param("userId", String.valueOf(userId)).session(session));
        return session;
    }

    @Test
    void inscribirseConPlazaDevuelveCreadoYAvisaDeQueTienePlaza() throws Exception {
        when(courseService.enroll(1, CLIENT_ID)).thenReturn(SubscriptionStatus.ACTIVE);

        mockMvc.perform(post(SUBSCRIPTIONS).session(sesionCliente).header("Accept-Language", "es"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.mensaje").value("Te has inscrito en el curso"));
    }

    @Test
    void inscribirseEnUnCursoCompletoAvisaDeLaListaDeEspera() throws Exception {
        when(courseService.enroll(1, CLIENT_ID)).thenReturn(SubscriptionStatus.WAITLIST);

        mockMvc.perform(post(SUBSCRIPTIONS).session(sesionCliente).header("Accept-Language", "es"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("WAITLIST"))
                .andExpect(jsonPath("$.mensaje").value(
                        "El curso está completo: estás en la lista de espera y entrarás si queda una plaza libre"));
    }

    @Test
    void siNoPuedeInscribirseDevuelveElMotivo() throws Exception {
        when(courseService.enroll(1, CLIENT_ID)).thenThrow(new ValidationException("course.alreadySubscribed"));

        mockMvc.perform(post(SUBSCRIPTIONS).session(sesionCliente).header("Accept-Language", "es"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }

    @Test
    void inscribirseEnUnCursoQueNoExisteEsNoEncontrado() throws Exception {
        when(courseService.enroll(1, CLIENT_ID)).thenThrow(new NotFoundException("course.notFound"));

        mockMvc.perform(post(SUBSCRIPTIONS).session(sesionCliente))
                .andExpect(status().isNotFound());
    }

    @Test
    void darseDeBajaDevuelveElAviso() throws Exception {
        mockMvc.perform(delete(MINE).session(sesionCliente).header("Accept-Language", "es"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Te has dado de baja del curso"));

        verify(courseService).unsubscribe(1, CLIENT_ID);
    }

    @Test
    void siNoPuedeDarseDeBajaDevuelveElMotivo() throws Exception {
        doThrow(new ValidationException("course.notSubscribed")).when(courseService).unsubscribe(1, CLIENT_ID);

        mockMvc.perform(delete(MINE).session(sesionCliente).header("Accept-Language", "es"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }

    @Test
    void soloUnClientePuedeInscribirseODarseDeBaja() throws Exception {
        MockHttpSession sesionAdmin = sesionDe(1);

        mockMvc.perform(post(SUBSCRIPTIONS).session(sesionAdmin)).andExpect(status().isForbidden());
        mockMvc.perform(delete(MINE).session(sesionAdmin)).andExpect(status().isForbidden());
        mockMvc.perform(post(SUBSCRIPTIONS)).andExpect(status().isForbidden());

        verify(courseService, never()).enroll(anyLong(), anyLong());
        verify(courseService, never()).unsubscribe(anyLong(), anyLong());
    }
}
