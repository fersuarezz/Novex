package giis.ips.controller.employee;

import giis.ips.config.ClubHours;
import giis.ips.config.WebConfig;
import giis.ips.controller.profile.ProfileController;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.employee.EmployeeDto;
import giis.ips.domain.model.employee.NewEmployeeDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.domain.model.workday.WorkdayType;
import giis.ips.security.ProfileSession;
import giis.ips.security.RoleInterceptor;
import giis.ips.service.employee.EmployeeService;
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
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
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

@WebMvcTest(controllers = {EmployeeController.class, ProfileController.class})
@Import({WebConfig.class, RoleInterceptor.class, ProfileSession.class})
class EmployeeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private EmployeeService employeeService;

    @MockitoBean
    private ClubHours clubHours;

    private final UserDto admin = new UserDto(1, "Laura", "García López", Role.ADMIN, true);
    private final UserDto empleado = new UserDto(2, "Carlos", "Martínez Ruiz", Role.EMPLOYEE, true);

    @BeforeEach
    void setUp() throws NotFoundException {
        when(userService.listActiveUsers()).thenReturn(List.of(admin, empleado));
        when(userService.changeToUser(1)).thenReturn(admin);
        when(userService.changeToUser(2)).thenReturn(empleado);
        when(clubHours.opening()).thenReturn(LocalTime.of(8, 0));
        when(clubHours.closing()).thenReturn(LocalTime.of(22, 0));
    }

    @Test
    void elAdminVeElListadoDeEmpleados() throws Exception {
        List<EmployeeDto> empleados = List.of(
                new EmployeeDto(5L, "12345678Z", "Ana", "López", "ana@example.com", null,null));
        when(employeeService.getAllActiveEmployees()).thenReturn(empleados);

        mockMvc.perform(get("/employees"))
                .andExpect(status().isOk())
                .andExpect(view().name("employee/list"))
                .andExpect(model().attribute("employees", empleados));
    }

    @Test
    void elAdminVeElFormularioDeAlta() throws Exception {
        mockMvc.perform(get("/employees/new"))
                .andExpect(status().isOk())
                .andExpect(view().name("employee/new"))
                .andExpect(model().attributeExists("dias", "tipos", "horas"));
    }

    @Test
    void unEmpleadoNoPuedeGestionarEmpleados() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/profile/change").param("userId", "2").session(session))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/employees").session(session)).andExpect(status().isForbidden());
        mockMvc.perform(get("/employees/new").session(session)).andExpect(status().isForbidden());
        mockMvc.perform(altaValida().session(session)).andExpect(status().isForbidden());
        mockMvc.perform(post("/employees/5/delete").session(session)).andExpect(status().isForbidden());

        verify(employeeService, never()).createEmployee(any());
        verify(employeeService, never()).deleteEmployee(anyLong());
    }

    @Test
    void crearEmpleadoRedirigeAlListadoConAviso() throws Exception {
        mockMvc.perform(altaValida().header("Accept-Language", "es"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/employees"))
                .andExpect(flash().attribute("mensajeOk", "Empleado 'Ana López' creado correctamente"));

        verify(employeeService).createEmployee(new NewEmployeeDto(
                "12345678Z", "Ana", "López", "ana@example.com", LocalTime.of(8, 0),
                Set.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY,
                        DayOfWeek.FRIDAY),
                LocalDate.of(2026, 11, 2), LocalDate.of(2027, 11, 2), WorkdayType.FULL_TIME));
    }

    @Test
    void sinRellenarLosDatosSeVuelveAlFormularioSinLlamarAlServicio() throws Exception {
        mockMvc.perform(post("/employees/new"))
                .andExpect(status().isOk())
                .andExpect(view().name("employee/new"))
                .andExpect(model().attribute("errorKey", "employee.form.invalid"));

        verify(employeeService, never()).createEmployee(any());
    }

    @Test
    void siFallaLaReglaDeNegocioSeVuelveAlFormularioConLaClaveDelError() throws Exception {
        when(employeeService.createEmployee(any())).thenThrow(new ApplicationException("employee.duplicateNif"));

        mockMvc.perform(altaValida())
                .andExpect(status().isOk())
                .andExpect(view().name("employee/new"))
                .andExpect(model().attribute("errorKey", "error.employee.duplicateNif"))
                .andExpect(model().attributeExists("employee"));
    }

    @Test
    void eliminarEmpleadoRedirigeAlListadoConAviso() throws Exception {
        mockMvc.perform(post("/employees/5/delete").header("Accept-Language", "es"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/employees"))
                .andExpect(flash().attribute("mensajeOk", "Empleado eliminado correctamente"));

        verify(employeeService).deleteEmployee(5L);
    }

    @Test
    void eliminarUnEmpleadoInexistenteRedirigeConElError() throws Exception {
        doThrow(new ApplicationException("employee.notFound")).when(employeeService).deleteEmployee(99L);

        mockMvc.perform(post("/employees/99/delete"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/employees"))
                .andExpect(flash().attribute("errorKey", "error.employee.notFound"))
                .andExpect(flash().attributeCount(1));
    }

    private MockHttpServletRequestBuilder altaValida() {
        return post("/employees/new")
                .param("nif", "12345678Z")
                .param("name", "Ana")
                .param("surname", "López")
                .param("email", "ana@example.com")
                .param("startTime", "08:00")
                .param("activeDays", "MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY")
                .param("contractStartDate", "2026-11-02")
                .param("contractEndDate", "2027-11-02")
                .param("workdayType", "FULL_TIME");
    }
}
