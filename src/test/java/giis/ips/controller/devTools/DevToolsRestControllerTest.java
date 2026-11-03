package giis.ips.controller.devTools;

import giis.ips.config.WebConfig;
import giis.ips.controller.RestExceptionHandler;
import giis.ips.controller.profile.ProfileController;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.facility.TypeUsage;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.facility.NewFacilityDto;
import giis.ips.security.ProfileSession;
import giis.ips.security.RoleInterceptor;
import giis.ips.service.devTools.DevToolsService;
import giis.ips.service.facility.FacilityService;
import giis.ips.service.user.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {DevToolsRestController.class, ProfileController.class})
@Import({WebConfig.class, RoleInterceptor.class, ProfileSession.class, RestExceptionHandler.class})
class DevToolsRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private DevToolsService devToolsService;

    @MockitoBean
    private FacilityService facilityService;

    @Test
    void creaUnTipoDeInstalacion() throws Exception {
        mockMvc.perform(post("/api/dev-tools/facility-types").header("Accept-Language", "es")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"SAUNA\",\"typeUsage\":\"INDIVIDUAL\",\"allowsConcurrentCourses\":true}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mensaje").value("Tipo de instalación «SAUNA» creado"));

        verify(facilityService).createFacilityType(new FacilityTypeDto("SAUNA", TypeUsage.INDIVIDUAL, true));
    }

    @Test
    void siElTipoNoEsValidoDevuelveElMotivo() throws Exception {
        doThrow(new ValidationException("facilityType.nameTaken", "POOL"))
                .when(facilityService).createFacilityType(any());

        mockMvc.perform(post("/api/dev-tools/facility-types").header("Accept-Language", "es")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"POOL\",\"typeUsage\":\"INDIVIDUAL\",\"allowsConcurrentCourses\":false}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Ya existe un tipo de instalación llamado «POOL»"));
    }

    @Test
    void creaUnaInstalacion() throws Exception {
        mockMvc.perform(post("/api/dev-tools/facilities").header("Accept-Language", "es")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Pista 5\",\"type\":\"OTHER\",\"capacity\":8}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mensaje").value("Instalación «Pista 5» creada"));

        verify(facilityService).createFacility(new NewFacilityDto("Pista 5", "OTHER", 8));
    }

    @Test
    void siLaInstalacionNoEsValidaDevuelveElMotivo() throws Exception {
        doThrow(new ValidationException("facility.invalidCapacity")).when(facilityService).createFacility(any());

        mockMvc.perform(post("/api/dev-tools/facilities").header("Accept-Language", "es")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Pista 5\",\"type\":\"OTHER\",\"capacity\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("El aforo debe ser mayor que cero"));
    }

    @Test
    void unCuerpoQueNoSePuedeLeerEsUnaPeticionIncorrecta() throws Exception {
        mockMvc.perform(post("/api/dev-tools/facility-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"SAUNA\",\"typeUsage\":\"INVENTADO\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(facilityService);
    }
}
