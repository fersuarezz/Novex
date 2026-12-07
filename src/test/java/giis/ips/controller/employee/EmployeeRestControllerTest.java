package giis.ips.controller.employee;

import giis.ips.config.WebConfig;
import giis.ips.controller.profile.ProfileController;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.exception.WorkdayOverwriteException;
import giis.ips.domain.model.employee.EmployeeDto;
import giis.ips.domain.model.employee.NewEmployeeDto;
import giis.ips.domain.model.employee.UpdateEmployeeDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.domain.model.workday.WorkdayDto;
import giis.ips.domain.model.workday.WorkdayType;
import giis.ips.security.ProfileSession;
import giis.ips.security.LoginInterceptor;
import giis.ips.security.LoginSettings;
import giis.ips.security.RoleInterceptor;
import giis.ips.service.employee.EmployeeService;
import giis.ips.service.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {EmployeeRestController.class, ProfileController.class})
@Import({WebConfig.class, RoleInterceptor.class, LoginInterceptor.class, LoginSettings.class, ProfileSession.class})
class EmployeeRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private EmployeeService employeeService;

    private static final String EMPLEADO_JSON = """
            {"nif":"12345678Z","name":"Ana","surname":"Lopez","email":"ana@example.com",
             "startTime":"08:00","activeDays":["MONDAY","TUESDAY","WEDNESDAY","THURSDAY","FRIDAY"],
             "contractStartDate":"2026-01-01","contractEndDate":"2026-12-31","workdayType":"FULL_TIME"}""";

    private static final String EDICION_JSON = """
            {"nif":"12345678Z","name":"Ana","surname":"Lopez","email":"ana@example.com",
             "startTime":"08:00","activeDays":["MONDAY","TUESDAY","WEDNESDAY","THURSDAY","FRIDAY"],
             "contractStartDate":"2026-01-01","contractEndDate":"2026-12-31","workdayType":"FULL_TIME"}""";

    private final UserDto admin =new UserDto(1, "Laura", "García López", true);
    private final UserDto empleado = new UserDto(2, "Carlos", "Martínez Ruiz", true);

    @BeforeEach
    void setUp() throws NotFoundException {
        when(userService.listActiveUsers()).thenReturn(List.of(admin, empleado));
        when(userService.changeToUser(1)).thenReturn(admin);
        when(userService.getRoles(1)).thenReturn(Set.of(Role.ADMIN));
        when(userService.changeToUser(2)).thenReturn(empleado);
        when(userService.getRoles(2)).thenReturn(Set.of(Role.EMPLOYEE));
    }

    @Test
    void obtenerUnEmpleadoDevuelveTodasSusJornadas() throws Exception {
        WorkdayDto vigente = new WorkdayDto(1L, WorkdayType.FULL_TIME, LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31), LocalTime.of(8, 0), Set.of(DayOfWeek.MONDAY), 5L);
        WorkdayDto futura = new WorkdayDto(2L, WorkdayType.PART_TIME, LocalDate.of(2027, 1, 1),
                LocalDate.of(2027, 12, 31), LocalTime.of(9, 0), Set.of(DayOfWeek.TUESDAY), 5L);
        when(employeeService.getEmployee(5L)).thenReturn(
                new EmployeeDto(5L, "12345678Z", "Ana", "Lopez", "ana@example.com", vigente, null,
                        List.of(vigente, futura)));

        mockMvc.perform(get("/api/employees/5").header("Accept-Language", "es"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.allWorkdays.length()").value(2))
                .andExpect(jsonPath("$.allWorkdays[0].id").value(1))
                .andExpect(jsonPath("$.allWorkdays[1].type").value("PART_TIME"));
    }

    @Test
    void obtenerUnEmpleadoDevuelveSusDatosYSuJornada() throws Exception {
        WorkdayDto jornada = new WorkdayDto(1L, WorkdayType.FULL_TIME, LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31), LocalTime.of(8, 0), Set.of(DayOfWeek.MONDAY), 5L);
        when(employeeService.getEmployee(5L)).thenReturn(
                new EmployeeDto(5L, "12345678Z", "Ana", "Lopez", "ana@example.com", jornada, null));

        mockMvc.perform(get("/api/employees/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.nif").value("12345678Z"))
                .andExpect(jsonPath("$.currentWorkday.type").value("FULL_TIME"));
    }

    @Test
    void obtenerUnEmpleadoInexistenteDevuelve404() throws Exception {
        when(employeeService.getEmployee(99L)).thenThrow(new NotFoundException("employee.notFound"));

        mockMvc.perform(get("/api/employees/99").header("Accept-Language", "es"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("No existe el empleado"));
    }

    @Test
    void crearUnEmpleadoDevuelve201ConElMensaje() throws Exception {
        mockMvc.perform(post("/api/employees")
                        .header("Accept-Language", "es")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(EMPLEADO_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mensaje").value("Empleado 'Ana Lopez' creado correctamente"));

        verify(employeeService).createEmployee(any(NewEmployeeDto.class));
    }

    @Test
    void crearUnEmpleadoSinIndicarSiEsEntrenadorLoCreaComoNoEntrenador() throws Exception {
        mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(EMPLEADO_JSON))
                .andExpect(status().isCreated());

        ArgumentCaptor<NewEmployeeDto> captor = ArgumentCaptor.forClass(NewEmployeeDto.class);
        verify(employeeService).createEmployee(captor.capture());
        assertFalse(captor.getValue().instructor());
    }

    @Test
    void crearUnEntrenadorLlegaMarcadoAlServicio() throws Exception {
        mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(EMPLEADO_JSON.replace("\"workdayType\"", "\"instructor\":true,\"workdayType\"")))
                .andExpect(status().isCreated());

        ArgumentCaptor<NewEmployeeDto> captor = ArgumentCaptor.forClass(NewEmployeeDto.class);
        verify(employeeService).createEmployee(captor.capture());
        assertTrue(captor.getValue().instructor());
    }

    @Test
    void crearUnEmpleadoSinNifDevuelve400SinLlamarAlServicio() throws Exception {
        String sinNif = EMPLEADO_JSON.replace("\"nif\":\"12345678Z\",", "");

        mockMvc.perform(post("/api/employees")
                        .header("Accept-Language", "es")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(sinNif))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(containsString("nif")));

        verify(employeeService, never()).createEmployee(any());
    }

    @Test
    void crearUnEmpleadoQueIncumpleUnaReglaDeNegocioDevuelve400ConElDetalle() throws Exception {
        when(employeeService.createEmployee(any(NewEmployeeDto.class)))
                .thenThrow(new ValidationException("employee.duplicateNif"));

        mockMvc.perform(post("/api/employees")
                        .header("Accept-Language", "es")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(EMPLEADO_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Ya existe un empleado con el mismo NIF"));
    }

    @Test
    void actualizarUnEmpleadoDevuelveElMensaje() throws Exception {
        mockMvc.perform(put("/api/employees/5")
                        .header("Accept-Language", "es")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(EDICION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Empleado 'Ana Lopez' actualizado correctamente"));

        verify(employeeService).update(eq(5L), any(UpdateEmployeeDto.class));
    }

    @Test
    void actualizarSinNombreDevuelve400SinLlamarAlServicio() throws Exception {
        String sinNombre = EDICION_JSON.replace("\"name\":\"Ana\",", "");

        mockMvc.perform(put("/api/employees/5")
                        .header("Accept-Language", "es")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(sinNombre))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(containsString("name")));

        verify(employeeService, never()).update(anyLong(), any());
    }

    @Test
    void actualizarSinNifDevuelve400SinLlamarAlServicio() throws Exception {
        String sinNif = EDICION_JSON.replace("\"nif\":\"12345678Z\",", "");

        mockMvc.perform(put("/api/employees/5")
                        .header("Accept-Language", "es")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(sinNif))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(containsString("nif")));

        verify(employeeService, never()).update(anyLong(), any());
    }

    @Test
    void actualizarConUnNifDuplicadoDevuelve400ConElDetalle() throws Exception {
        doThrow(new ValidationException("employee.duplicateNif"))
                .when(employeeService).update(eq(5L), any(UpdateEmployeeDto.class));

        mockMvc.perform(put("/api/employees/5")
                        .header("Accept-Language", "es")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(EDICION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Ya existe un empleado con el mismo NIF"));
    }

    @Test
    void actualizarUnaJornadaQueSobrescribeOtraDevuelve409ConLasDosJornadasEnElDetalle() throws Exception {
        WorkdayDto existente = new WorkdayDto(3L, WorkdayType.FULL_TIME, LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31), LocalTime.of(8, 0),
                Set.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY), 5L);
        WorkdayDto nueva = new WorkdayDto(null, WorkdayType.PART_TIME, LocalDate.of(2026, 3, 1),
                LocalDate.of(2026, 6, 30), LocalTime.of(10, 0),
                Set.of(DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY), 5L);
        doThrow(new WorkdayOverwriteException(existente, nueva))
                .when(employeeService).update(eq(5L), any(UpdateEmployeeDto.class));

        mockMvc.perform(put("/api/employees/5")
                        .header("Accept-Language", "es")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(EDICION_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("1 ene 2026 – 31 dic 2026, Jornada completa, 08:00, L M X J V")))
                .andExpect(jsonPath("$.detail").value(containsString("1 mar 2026 – 30 jun 2026, Media jornada, 10:00, M X J V S")));
    }

    @Test
    void actualizarConUnEmailInvalidoDevuelve400SinLlamarAlServicio() throws Exception {
        String emailInvalido = EDICION_JSON.replace("ana@example.com", "no-es-un-email");

        mockMvc.perform(put("/api/employees/5")
                        .header("Accept-Language", "es")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(emailInvalido))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(containsString("email")));

        verify(employeeService, never()).update(anyLong(), any());
    }

    @Test
    void actualizarUnEmpleadoInexistenteDevuelve404() throws Exception {
        doThrow(new NotFoundException("employee.notFound"))
                .when(employeeService).update(eq(99L), any(UpdateEmployeeDto.class));

        mockMvc.perform(put("/api/employees/99")
                        .header("Accept-Language", "es")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(EDICION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("No existe el empleado"));
    }

    @Test
    void actualizarConUnaReglaDeNegocioIncumplidaDevuelve400ConElDetalle() throws Exception {
        doThrow(new ValidationException("employee.duplicateEmail"))
                .when(employeeService).update(eq(5L), any(UpdateEmployeeDto.class));

        mockMvc.perform(put("/api/employees/5")
                        .header("Accept-Language", "es")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(EDICION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(containsString("Ya existe un empleado")));
    }

    @Test
    void actualizarUnaJornadaQueDejaAlEquipoSinCoberturaDevuelve400ConElDetalle() throws Exception {
        doThrow(new ValidationException("team.notCoveredOn", LocalDate.of(2026, 12, 2)))
                .when(employeeService).update(eq(5L), any(UpdateEmployeeDto.class));

        mockMvc.perform(put("/api/employees/5")
                        .header("Accept-Language", "es")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(EDICION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(containsString("dejaría de estar cubierto")));
    }

    @Test
    void unEmpleadoNoPuedeActualizarEmpleados() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/profile/change").param("userId", "2").session(session))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(put("/api/employees/5")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(EDICION_JSON))
                .andExpect(status().isForbidden());

        verify(employeeService, never()).update(anyLong(), any());
    }

    @Test
    void restablecerLaContrasenaDevuelveLaNuevaUnaSolaVez() throws Exception {
        when(employeeService.resetPassword(5L)).thenReturn("Abcdefgh234567");

        mockMvc.perform(post("/api/employees/5/password").header("Accept-Language", "es"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Contraseña restablecida correctamente"))
                .andExpect(jsonPath("$.password").value("Abcdefgh234567"));
    }

    @Test
    void restablecerLaContrasenaDeUnEmpleadoInexistenteDevuelve404() throws Exception {
        when(employeeService.resetPassword(99L)).thenThrow(new NotFoundException("employee.notFound"));

        mockMvc.perform(post("/api/employees/99/password").header("Accept-Language", "es"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("No existe el empleado"));
    }

    @Test
    void unEmpleadoNoPuedeRestablecerContrasenas() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/profile/change").param("userId", "2").session(session))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(post("/api/employees/5/password").session(session))
                .andExpect(status().isForbidden());

        verify(employeeService, never()).resetPassword(anyLong());
    }

    @Test
    void desactivarUnEmpleadoDevuelveElMensaje() throws Exception {
        mockMvc.perform(post("/api/employees/5/deactivate").header("Accept-Language", "es"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Empleado eliminado correctamente"));

        verify(employeeService).deactivateEmployee(5L);
    }

    @Test
    void desactivarUnEmpleadoInexistenteDevuelve404ConElDetalle() throws Exception {
        doThrow(new NotFoundException("employee.notFound")).when(employeeService).deactivateEmployee(99L);

        mockMvc.perform(post("/api/employees/99/deactivate").header("Accept-Language", "es"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("No existe el empleado"));
    }

    @Test
    void desactivarUnEmpleadoQueDejaAlEquipoSinCoberturaDevuelve400ConElDetalle() throws Exception {
        doThrow(new ValidationException("team.notCoveredOn", LocalDate.of(2026, 12, 2)))
                .when(employeeService).deactivateEmployee(5L);

        mockMvc.perform(post("/api/employees/5/deactivate").header("Accept-Language", "es"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(containsString("dejaría de estar cubierto")));
    }

    @Test
    void eliminarUnaJornadaDevuelveElMensaje() throws Exception {
        mockMvc.perform(delete("/api/employees/5/workdays/8").header("Accept-Language", "es"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Jornada eliminada correctamente"));

        verify(employeeService).deleteWorkday(5L, 8L);
    }

    @Test
    void eliminarUnaJornadaInexistenteDevuelve404ConElDetalle() throws Exception {
        doThrow(new NotFoundException("workday.notFound")).when(employeeService).deleteWorkday(5L, 99L);

        mockMvc.perform(delete("/api/employees/5/workdays/99").header("Accept-Language", "es"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("No existe la jornada"));
    }

    @Test
    void eliminarUnaJornadaNoFuturaDevuelve400ConElDetalle() throws Exception {
        doThrow(new ValidationException("workday.onlyFutureDeletable")).when(employeeService).deleteWorkday(5L, 8L);

        mockMvc.perform(delete("/api/employees/5/workdays/8").header("Accept-Language", "es"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Solo se pueden eliminar jornadas futuras"));
    }

    @Test
    void eliminarUnaJornadaQueDejaAlEquipoSinCoberturaDevuelve400ConElDetalle() throws Exception {
        doThrow(new ValidationException("team.notCoveredOn", LocalDate.of(2026, 12, 2)))
                .when(employeeService).deleteWorkday(5L, 8L);

        mockMvc.perform(delete("/api/employees/5/workdays/8").header("Accept-Language", "es"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(containsString("dejaría de estar cubierto")));
    }

    @Test
    void unEmpleadoNoPuedeEliminarJornadas() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/profile/change").param("userId", "2").session(session))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(delete("/api/employees/5/workdays/8").session(session))
                .andExpect(status().isForbidden());

        verify(employeeService, never()).deleteWorkday(anyLong(), anyLong());
    }

    @Test
    void soloSePuedeDesactivarConPost() throws Exception {
        mockMvc.perform(get("/api/employees/5/deactivate"))
                .andExpect(status().isMethodNotAllowed());

        verify(employeeService, never()).deactivateEmployee(anyLong());
    }

    @Test
    void unEmpleadoNoPuedeDesactivarEmpleados() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/profile/change").param("userId", "2").session(session))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(post("/api/employees/5/deactivate").session(session))
                .andExpect(status().isForbidden());

        verify(employeeService, never()).deactivateEmployee(anyLong());
    }
}
