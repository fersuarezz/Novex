package giis.ips.controller.facility;

import giis.ips.config.WebConfig;
import giis.ips.controller.profile.ProfileController;
import giis.ips.domain.model.course.CourseDto;
import giis.ips.domain.model.course.CourseSchedule;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.exception.ForbiddenException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.facility.BookType;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.facility.pool.PoolMeasurementHistoryDto;
import giis.ips.domain.model.facility.timeline.FacilityTimeline;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.security.ProfileSession;
import giis.ips.security.LoginInterceptor;
import giis.ips.security.LoginSettings;
import giis.ips.security.RoleInterceptor;
import giis.ips.service.course.CourseService;
import giis.ips.service.facility.FacilityService;
import giis.ips.service.facility.FacilityTimelineService;
import giis.ips.service.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(controllers = {FacilityController.class, ProfileController.class})
@Import({WebConfig.class, RoleInterceptor.class, LoginInterceptor.class, LoginSettings.class, ProfileSession.class, FacilityControllerTest.FixedClock.class})
class FacilityControllerTest {

    /** «Hoy» es el miércoles 18 de noviembre de 2026, para que la semana actual no dependa del día en que se ejecuta. */
    @TestConfiguration(proxyBeanMethods = false)
    static class FixedClock {
        @Bean
        Clock clock() {
            return Clock.fixed(Instant.parse("2026-11-18T10:00:00Z"), ZoneOffset.UTC);
        }
    }

    private static final FacilityTypeDto POOL = new FacilityTypeDto("POOL", BookType.INDIVIDUAL);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private FacilityService facilityService;

    @MockitoBean
    private CourseService courseService;

    @MockitoBean
    private FacilityTimelineService timelineService;

    @Autowired
    private Clock clock;

    private final UserDto admin = new UserDto(1, "Laura", "García López", true);
    private final UserDto empleado = new UserDto(2, "Carlos", "Martínez Ruiz", true);
    private final UserDto usuario = new UserDto(8, "Sergio", "Ramos", true);

    private final FacilityDto piscina = new FacilityDto(1, "Piscina Centro", POOL, 20, 1L);

    @BeforeEach
    void setUp() throws Exception {
        when(userService.listActiveUsers()).thenReturn(List.of(admin, empleado, usuario));
        when(userService.changeToUser(1)).thenReturn(admin);
        when(userService.getRoles(1)).thenReturn(Set.of(Role.ADMIN));
        when(userService.changeToUser(2)).thenReturn(empleado);
        when(userService.getRoles(2)).thenReturn(Set.of(Role.EMPLOYEE));
        when(userService.changeToUser(8)).thenReturn(usuario);
        when(userService.getRoles(8)).thenReturn(Set.of(Role.CLIENT));
    }

    @Test
    void elAdminVeTodasLasInstalaciones() throws Exception {
        when(facilityService.getFacilities(null, 1)).thenReturn(List.of(piscina));

        mockMvc.perform(get("/facilities"))
                .andExpect(status().isOk())
                .andExpect(view().name("facility/list"))
                .andExpect(model().attribute("facilities", List.of(piscina)))
                .andExpect(model().attributeDoesNotExist("selectedType"));
    }

    @Test
    void laVistaRecibeLasPiscinasQuePuedeMedirElEmpleado() throws Exception {
        when(facilityService.getFacilities(null, 2)).thenReturn(List.of(piscina));
        when(facilityService.getMeasurablePoolIds(2)).thenReturn(Set.of(1L));

        mockMvc.perform(get("/facilities").session(sesionDe(2)))
                .andExpect(status().isOk())
                .andExpect(model().attribute("measurablePoolIds", Set.of(1L)));
    }

    @Test
    void filtrarPorPiscinasPasaElTipoAlServicio() throws Exception {
        when(facilityService.getFacilityTypes()).thenReturn(List.of(POOL));
        when(facilityService.getFacilities("POOL", 1)).thenReturn(List.of(piscina));

        mockMvc.perform(get("/facilities").param("type", "POOL"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("selectedType", "POOL"))
                .andExpect(model().attribute("facilities", List.of(piscina)));
    }

    @Test
    void unTipoDesconocidoEsUnaPeticionIncorrecta() throws Exception {
        mockMvc.perform(get("/facilities").param("type", "SAUNA"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unClientePuedeVerLasInstalaciones() throws Exception {
        when(facilityService.getFacilities(null, 8)).thenReturn(List.of(piscina));

        mockMvc.perform(get("/facilities").session(sesionDe(8)))
                .andExpect(status().isOk())
                .andExpect(view().name("facility/list"))
                .andExpect(model().attribute("facilities", List.of(piscina)));
    }

    private FacilityTimeline semanaVacia() {
        return FacilityTimeline.of(LocalDate.now(clock), List.of(), LocalTime.of(8, 0), LocalTime.of(22, 0), day -> true);
    }

    @Test
    void laVistaDeUnaInstalacionMuestraSusCursos() throws Exception {
        CourseSchedule horario = new CourseSchedule(LocalDate.of(2026, 11, 2), LocalDate.of(2026, 12, 18),
                LocalTime.of(17, 0), 60, EnumSet.of(DayOfWeek.MONDAY));
        CourseDto curso = new CourseDto(5, "Natación", horario, 10, 1, "Piscina Centro", 3L, "Ana Pérez", 4, 0);
        when(facilityService.getFacility(1, 2)).thenReturn(piscina);
        when(courseService.listCoursesByFacility(1)).thenReturn(List.of(curso));
        when(timelineService.getWeek(eq(1L), any(), anyBoolean())).thenReturn(semanaVacia());

        mockMvc.perform(get("/facilities/1").session(sesionDe(2)))
                .andExpect(status().isOk())
                .andExpect(view().name("facility/detail"))
                .andExpect(model().attribute("facility", piscina))
                .andExpect(model().attribute("courses", List.of(curso)))
                .andExpect(model().attributeExists("today", "now", "days", "slotKinds"));
    }

    @Test
    void elCalendarioMuestraLaSemanaPedida() throws Exception {
        when(facilityService.getFacility(1, 2)).thenReturn(piscina);
        FacilityTimeline semana = FacilityTimeline.of(LocalDate.of(2020, 11, 2), List.of(),
                LocalTime.of(8, 0), LocalTime.of(22, 0), day -> true);
        when(timelineService.getWeek(1, LocalDate.of(2020, 11, 4), false)).thenReturn(semana);

        mockMvc.perform(get("/facilities/1").param("week", "2020-11-04").session(sesionDe(2)))
                .andExpect(status().isOk())
                .andExpect(model().attribute("timeline", semana))
                .andExpect(model().attribute("previousWeek", LocalDate.of(2020, 10, 26)))
                .andExpect(model().attribute("nextWeek", LocalDate.of(2020, 11, 9)))
                .andExpect(model().attribute("isCurrentWeek", false));
    }

    @Test
    void sinSemanaMuestraLaActual() throws Exception {
        when(facilityService.getFacility(1, 2)).thenReturn(piscina);
        LocalDate hoy = LocalDate.now(clock);
        FacilityTimeline semana = FacilityTimeline.of(hoy, List.of(), LocalTime.of(8, 0), LocalTime.of(22, 0), day -> true);
        when(timelineService.getWeek(1, hoy, false)).thenReturn(semana);

        mockMvc.perform(get("/facilities/1").session(sesionDe(2)))
                .andExpect(status().isOk())
                .andExpect(model().attribute("isCurrentWeek", true));
    }

    @Test
    void unaSemanaConFormatoIncorrectoEsUnaPeticionIncorrecta() throws Exception {
        mockMvc.perform(get("/facilities/1").param("week", "ayer").session(sesionDe(2)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unEmpleadoDeOtroEquipoNoPuedeVerLaInstalacion() throws Exception {
        when(facilityService.getFacility(1, 2)).thenThrow(new ForbiddenException("measurement.notTeamMember"));

        mockMvc.perform(get("/facilities/1").session(sesionDe(2)))
                .andExpect(status().isForbidden());

        verify(courseService, never()).listCoursesByFacility(anyLong());
    }

    @Test
    void laVistaDeUnaInstalacionInexistenteDa404() throws Exception {
        when(facilityService.getFacility(99, 1)).thenThrow(new NotFoundException("facility.notFound"));

        mockMvc.perform(get("/facilities/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void unClientePuedeVerLaVistaDeUnaInstalacion() throws Exception {
        when(facilityService.getFacility(1, 8)).thenReturn(piscina);
        when(timelineService.getWeek(eq(1L), any(), anyBoolean())).thenReturn(semanaVacia());

        mockMvc.perform(get("/facilities/1").session(sesionDe(8)))
                .andExpect(status().isOk())
                .andExpect(view().name("facility/detail"));
    }

    @Test
    void unClienteNoPuedeVerElHistorialDeMediciones() throws Exception {
        mockMvc.perform(get("/facilities/1/measurements").session(sesionDe(8)))
                .andExpect(status().isForbidden());

        verify(facilityService, never()).getMeasurementHistory(anyLong(), anyLong());
    }

    @Test
    void muestraElHistorialDeMedicionesDeUnaPiscina() throws Exception {
        PoolMeasurementHistoryDto medicion = new PoolMeasurementHistoryDto(3, new BigDecimal("7.4"),
                new BigDecimal("1.2"), new BigDecimal("100"), new BigDecimal("40"), new BigDecimal("250"),
                LocalDateTime.of(2026, 10, 14, 9, 30), "Carlos Martinez Ruiz", 7L);
        when(facilityService.getPool(1)).thenReturn(piscina);
        when(facilityService.getMeasurementHistory(1, 2)).thenReturn(List.of(medicion));

        mockMvc.perform(get("/facilities/1/measurements").session(sesionDe(2)))
                .andExpect(status().isOk())
                .andExpect(view().name("facility/measurements"))
                .andExpect(model().attribute("facility", piscina))
                .andExpect(model().attribute("measurements", List.of(medicion)));
    }

    @Test
    void unEmpleadoDeOtroEquipoNoPuedeVerElHistorial() throws Exception {
        when(facilityService.getPool(1)).thenReturn(piscina);
        when(facilityService.getMeasurementHistory(1, 2)).thenThrow(new ForbiddenException("measurement.notTeamMember"));

        mockMvc.perform(get("/facilities/1/measurements").session(sesionDe(2)))
                .andExpect(status().isForbidden());
    }

    @Test
    void elHistorialDeUnaInstalacionInexistenteDa404() throws Exception {
        when(facilityService.getPool(99)).thenThrow(new NotFoundException("facility.notFound"));

        mockMvc.perform(get("/facilities/99/measurements").session(sesionDe(2)))
                .andExpect(status().isNotFound());
    }

    @Test
    void unUsuarioNoPuedeVerElHistorialDeMediciones() throws Exception {
        mockMvc.perform(get("/facilities/1/measurements").session(sesionDe(8)))
                .andExpect(status().isForbidden());

        verify(facilityService, never()).getMeasurementHistory(anyLong(), anyLong());
    }

    @Test
    void soloElAdministradorPideElCalendarioConLosDatosDeQuienReserva() throws Exception {
        when(timelineService.getWeek(eq(1L), any(), anyBoolean())).thenReturn(semanaVacia());

        mockMvc.perform(get("/facilities/1").session(sesionDe(1))).andExpect(status().isOk());
        verify(timelineService).getWeek(eq(1L), any(), eq(true));

        mockMvc.perform(get("/facilities/1").session(sesionDe(8))).andExpect(status().isOk());
        verify(timelineService).getWeek(eq(1L), any(), eq(false));
    }

    private MockHttpSession sesionDe(long userId) throws Exception {
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/profile/change").param("userId", String.valueOf(userId)).session(session))
                .andExpect(status().is3xxRedirection());
        return session;
    }
}
