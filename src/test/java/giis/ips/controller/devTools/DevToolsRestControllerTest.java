package giis.ips.controller.devTools;

import giis.ips.config.WebConfig;
import giis.ips.controller.RestExceptionHandler;
import giis.ips.controller.profile.ProfileController;
import giis.ips.domain.exception.DevToolsException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.facility.BookType;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.facility.NewFacilityDto;
import giis.ips.security.LoginMode;
import giis.ips.security.ProfileSession;
import giis.ips.security.LoginInterceptor;
import giis.ips.security.LoginSettings;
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
@Import({WebConfig.class, RoleInterceptor.class, LoginInterceptor.class, LoginSettings.class, ProfileSession.class, RestExceptionHandler.class})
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
    void sinElegirDatosCargaSoloLosGenerales() throws Exception {
        mockMvc.perform(post("/api/dev-tools/load").header("Accept-Language", "es").param("dataSet", ""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Datos iniciales cargados"));

        verify(devToolsService).loadInitialData(null);
    }

    @Test
    void cargaLosDatosDelDesarrolladorElegido() throws Exception {
        mockMvc.perform(post("/api/dev-tools/load").header("Accept-Language", "es").param("dataSet", "diego"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Datos iniciales cargados con data-diego.sql"));

        verify(devToolsService).loadInitialData("diego");
    }

    @Test
    void unosDatosQueNoExistenDanNoEncontrado() throws Exception {
        doThrow(new NotFoundException("devtools.dataSet.notFound", "nadie")).when(devToolsService).loadInitialData("nadie");

        mockMvc.perform(post("/api/dev-tools/load").header("Accept-Language", "es").param("dataSet", "nadie"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("No existe el fichero de datos data-nadie.sql"));
    }

    @Test
    void siUnScriptFallaDiceCual() throws Exception {
        doThrow(new DevToolsException("devtools.scriptError", "data/data-diego.sql"))
                .when(devToolsService).loadInitialData("diego");

        mockMvc.perform(post("/api/dev-tools/load").header("Accept-Language", "es").param("dataSet", "diego"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.detail").value("Error al ejecutar el script data/data-diego.sql"));
    }

    @Test
    void creaUnTipoDeInstalacion() throws Exception {
        mockMvc.perform(post("/api/dev-tools/facility-types").header("Accept-Language", "es")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"SAUNA\",\"bookType\":\"INDIVIDUAL\",\"allowsConcurrentCourses\":true}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mensaje").value("Tipo de instalación «SAUNA» creado"));

        verify(facilityService).createFacilityType(new FacilityTypeDto("SAUNA", BookType.INDIVIDUAL, true));
    }

    @Test
    void siElTipoNoEsValidoDevuelveElMotivo() throws Exception {
        doThrow(new ValidationException("facilityType.nameTaken", "POOL"))
                .when(facilityService).createFacilityType(any());

        mockMvc.perform(post("/api/dev-tools/facility-types").header("Accept-Language", "es")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"POOL\",\"bookType\":\"INDIVIDUAL\",\"allowsConcurrentCourses\":false}"))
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
                        .content("{\"name\":\"SAUNA\",\"bookType\":\"INVENTADO\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(facilityService);
    }

    @Autowired
    private LoginSettings loginSettings;

    @Test
    void cambiaElModoDeInicioDeSesion() throws Exception {
        try {
            mockMvc.perform(post("/api/dev-tools/login-mode").param("mode", "LOGIN").header("Accept-Language", "es"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.mensaje").value("Hay que iniciar sesión con correo y contraseña"));
            org.junit.jupiter.api.Assertions.assertEquals(LoginMode.LOGIN, loginSettings.getMode());

            mockMvc.perform(post("/api/dev-tools/login-mode").param("mode", "DROPDOWN").header("Accept-Language", "es"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.mensaje").value("Se cambia de usuario con el desplegable"));
            org.junit.jupiter.api.Assertions.assertEquals(LoginMode.DROPDOWN, loginSettings.getMode());
        } finally {
            loginSettings.setMode(LoginMode.DROPDOWN);
        }
    }

    @Test
    void unModoDesconocidoEsUnaPeticionIncorrecta() throws Exception {
        mockMvc.perform(post("/api/dev-tools/login-mode").param("mode", "OTRO"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void lasHerramientasDeDesarrolloSePuedenUsarConElInicioDeSesionExigido() throws Exception {
        loginSettings.setMode(LoginMode.LOGIN);
        try {
            mockMvc.perform(post("/api/dev-tools/login-mode").param("mode", "DROPDOWN"))
                    .andExpect(status().isOk());
        } finally {
            loginSettings.setMode(LoginMode.DROPDOWN);
        }
    }
}
