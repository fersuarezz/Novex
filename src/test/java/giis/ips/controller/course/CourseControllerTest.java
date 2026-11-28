package giis.ips.controller.course;

import giis.ips.config.ClockConfig;
import giis.ips.config.ClubHours;
import giis.ips.config.WebConfig;
import giis.ips.controller.profile.ProfileController;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.booking.CancelledBookingDto;
import giis.ips.domain.model.course.CreatedCourse;
import giis.ips.domain.model.course.NewCourseDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.domain.model.facility.BookType;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.security.ProfileSession;
import giis.ips.security.LoginInterceptor;
import giis.ips.security.LoginSettings;
import giis.ips.security.RoleInterceptor;
import giis.ips.service.course.CourseService;
import giis.ips.service.facility.FacilityService;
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
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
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

@WebMvcTest(controllers = {CourseController.class, ProfileController.class})
@Import({WebConfig.class, RoleInterceptor.class, LoginInterceptor.class, LoginSettings.class, ProfileSession.class, ClockConfig.class})
class CourseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private CourseService courseService;

    @MockitoBean
    private FacilityService facilityService;

    @MockitoBean
    private ClubHours clubHours;

    private final UserDto admin = new UserDto(1, "Laura", "García López", true);
    private final UserDto empleado = new UserDto(2, "Carlos", "Martínez Ruiz", true);
    private final UserDto cliente = new UserDto(3, "Sergio", "Ramos Iglesias", true);

    @BeforeEach
    void setUp() throws ApplicationException {
        when(userService.listActiveUsers()).thenReturn(List.of(admin, empleado, cliente));
        when(userService.changeToUser(1)).thenReturn(admin);
        when(userService.getRoles(1)).thenReturn(Set.of(Role.ADMIN));
        when(userService.changeToUser(2)).thenReturn(empleado);
        when(userService.getRoles(2)).thenReturn(Set.of(Role.EMPLOYEE));
        when(userService.changeToUser(3)).thenReturn(cliente);
        when(userService.getRoles(3)).thenReturn(Set.of(Role.CLIENT));
        when(clubHours.opening()).thenReturn(LocalTime.of(8, 0));
        when(clubHours.closing()).thenReturn(LocalTime.of(10, 0));
        when(courseService.createCourse(any())).thenReturn(new CreatedCourse(7L, List.of()));
    }

    @Test
    void elAdminVeElListadoDeCursos() throws Exception {
        mockMvc.perform(get("/courses"))
                .andExpect(status().isOk())
                .andExpect(view().name("courses/index"))
                .andExpect(model().attributeExists("courses", "today", "days"));

        verify(courseService).listCourses();
    }

    @Test
    void elFormularioOfreceInstalacionesEntrenadoresYHorasDeComienzoCadaMediaHora() throws Exception {
        mockMvc.perform(get("/courses/new"))
                .andExpect(status().isOk())
                .andExpect(view().name("courses/new"))
                .andExpect(model().attributeExists("course", "facilities", "instructors", "days", "openingHours"))
                .andExpect(model().attribute("hours", List.of(
                        LocalTime.of(8, 0), LocalTime.of(8, 30), LocalTime.of(9, 0), LocalTime.of(9, 30))));
    }

    @Test
    void desdeUnaInstalacionElFormularioLlegaConEllaElegida() throws Exception {
        FacilityDto piscina = new FacilityDto(4, "Piscina", new FacilityTypeDto("POOL", BookType.INDIVIDUAL), 20, null);
        when(facilityService.listFacilities()).thenReturn(List.of(piscina));

        mockMvc.perform(get("/courses/new").param("facilityId", "4"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("course", CourseForm.forFacility(4)));
    }

    @Test
    void siLaInstalacionNoExisteElFormularioSeAbreVacio() throws Exception {
        when(facilityService.listFacilities()).thenReturn(List.of());

        mockMvc.perform(get("/courses/new").param("facilityId", "99"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("course", CourseForm.empty()));
    }

    @Test
    void soloSeOfreceDeLunesASabado() throws Exception {
        mockMvc.perform(get("/courses/new"))
                .andExpect(model().attribute("days", java.util.EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.SATURDAY)));
    }

    @Test
    void elEmpleadoYElClienteNoPuedenGestionarCursos() throws Exception {
        for (String userId : List.of("2", "3")) {
            MockHttpSession session = new MockHttpSession();
            mockMvc.perform(post("/profile/change").param("userId", userId).session(session))
                    .andExpect(status().is3xxRedirection());

            mockMvc.perform(get("/courses").session(session)).andExpect(status().isForbidden());
            mockMvc.perform(get("/courses/new").session(session)).andExpect(status().isForbidden());
            mockMvc.perform(cursoValido().session(session)).andExpect(status().isForbidden());
        }
        verify(courseService, never()).createCourse(any());
    }

    @Test
    void crearUnCursoRedirigeAlListadoConAviso() throws Exception {
        mockMvc.perform(cursoValido().header("Accept-Language", "es"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/courses"))
                .andExpect(flash().attribute("mensajeOk", "Curso 'Natación' creado correctamente"));

        verify(courseService).createCourse(new NewCourseDto("Natación",
                LocalDate.of(2026, 11, 2), LocalDate.of(2026, 12, 18), LocalTime.of(17, 0), 60,
                Set.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), 20, 2L, 5L));
    }

    @Test
    void siNoSeCancelaNingunaReservaNoHayNadaQueAvisar() throws Exception {
        mockMvc.perform(cursoValido())
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("cancelledBookings", List.of()));
    }

    @Test
    void lasReservasCanceladasSePasanAlListadoParaAvisarAlAdministrador() throws Exception {
        List<CancelledBookingDto> canceladas = List.of(
                new CancelledBookingDto("Alberto Suárez", "Piscina", LocalDateTime.of(2026, 11, 2, 17, 0)));
        when(courseService.createCourse(any())).thenReturn(new CreatedCourse(7L, canceladas));

        mockMvc.perform(cursoValido())
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("cancelledBookings", canceladas));
    }

    @Test
    void siFaltanDatosSeVuelveAlFormularioSinLlamarAlServicio() throws Exception {
        mockMvc.perform(post("/courses").param("name", "Natación"))
                .andExpect(status().isOk())
                .andExpect(view().name("courses/new"))
                .andExpect(model().attributeExists("error", "facilities", "instructors", "hours"));

        verify(courseService, never()).createCourse(any());
    }

    @Test
    void siFallaUnaReglaDeNegocioSeVuelveAlFormularioConElErrorYLosDatosEscritos() throws Exception {
        when(courseService.createCourse(any()))
                .thenThrow(new ValidationException("course.instructorBusy", "Pilates"));

        mockMvc.perform(cursoValido().header("Accept-Language", "es"))
                .andExpect(status().isOk())
                .andExpect(view().name("courses/new"))
                .andExpect(model().attributeExists("error"))
                .andExpect(model().attribute("course", new CourseForm("Natación",
                        LocalDate.of(2026, 11, 2), LocalDate.of(2026, 12, 18), LocalTime.of(17, 0), 60,
                        Set.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), 20, 2L, 5L)));
    }

    @Test
    void lasFechasDelErrorSeMuestranEnElIdiomaDelUsuario() throws Exception {
        when(courseService.createCourse(any())).thenThrow(new ValidationException("course.facilityCapacityExceeded",
                LocalDate.of(2026, 11, 5), LocalTime.of(17, 0), 40));

        mockMvc.perform(cursoValido().header("Accept-Language", "es"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("error",
                        "Con los demás cursos de la instalación, el 5 nov 2026 a las 17:00 se superaría su aforo (40)"));
    }

    @Test
    void sinDiasMarcadosSeLlamaAlServicioConUnConjuntoVacio() throws Exception {
        mockMvc.perform(post("/courses")
                        .param("name", "Natación")
                        .param("startDate", "2026-11-02").param("endDate", "2026-12-18")
                        .param("startTime", "17:00").param("durationMin", "60")
                        .param("capacity", "20").param("facilityId", "2").param("instructorId", "5"))
                .andExpect(status().is3xxRedirection());

        verify(courseService).createCourse(new NewCourseDto("Natación",
                LocalDate.of(2026, 11, 2), LocalDate.of(2026, 12, 18), LocalTime.of(17, 0), 60,
                Set.of(), 20, 2L, 5L));
    }

    private MockHttpServletRequestBuilder cursoValido() {
        return post("/courses")
                .param("name", "  Natación ")
                .param("startDate", "2026-11-02")
                .param("endDate", "2026-12-18")
                .param("startTime", "17:00")
                .param("durationMin", "60")
                .param("days", "MONDAY", "WEDNESDAY")
                .param("capacity", "20")
                .param("facilityId", "2")
                .param("instructorId", "5");
    }
}
