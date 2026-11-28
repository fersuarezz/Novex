package giis.ips.controller.audit;

import giis.ips.config.WebConfig;
import giis.ips.controller.HomeController;
import giis.ips.controller.profile.ProfileController;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.audit.ActorRole;
import giis.ips.domain.model.audit.AuditAction;
import giis.ips.domain.model.audit.AuditExport;
import giis.ips.domain.model.audit.AuditFilter;
import giis.ips.domain.model.audit.AuditModule;
import giis.ips.domain.model.audit.ExportFormat;
import giis.ips.domain.model.audit.ExportRequest;
import giis.ips.domain.model.audit.ExportSection;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.security.LoginInterceptor;
import giis.ips.security.LoginSettings;
import giis.ips.security.ProfileSession;
import giis.ips.security.RoleInterceptor;
import giis.ips.service.audit.AuditService;
import giis.ips.service.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(controllers = {AuditController.class, ProfileController.class, HomeController.class})
@Import({WebConfig.class, RoleInterceptor.class, LoginInterceptor.class, LoginSettings.class, ProfileSession.class})
class AuditControllerTest {

    private static final DateRange ESTE_MES = new DateRange(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 18));
    private static final String CARLA = "U-0000AAAA";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private AuditService auditService;

    private final UserDto admin = new UserDto(1, "Laura", "García López", true);
    private final UserDto empleado = new UserDto(2, "Carlos", "Martínez Ruiz", true);
    private final UserDto cliente = new UserDto(3, "Sergio", "Ramos Iglesias", true);
    private final UserDto auditora = new UserDto(38, "Elisa", "Navarro Quintana", true);

    private MockHttpSession session;

    @BeforeEach
    void setUp() throws Exception {
        when(userService.listActiveUsers()).thenReturn(List.of(admin, empleado, cliente, auditora));
        stubUser(admin, Role.ADMIN);
        stubUser(empleado, Role.EMPLOYEE);
        stubUser(cliente, Role.CLIENT);
        stubUser(auditora, Role.AUDITOR);
        when(auditService.search(any(), any())).thenAnswer(invocation -> Page.empty(invocation.getArgument(1)));
        when(auditService.actors()).thenReturn(List.of(CARLA));
        when(auditService.actorId(CARLA)).thenReturn(Optional.of(3L));
        when(auditService.defaultRange()).thenReturn(ESTE_MES);

        session = as(auditora);
    }

    private void stubUser(UserDto user, Role role) throws NotFoundException {
        when(userService.changeToUser(user.id())).thenReturn(user);
        when(userService.getRoles(user.id())).thenReturn(Set.of(role));
    }

    private MockHttpSession as(UserDto user) throws Exception {
        MockHttpSession newSession = new MockHttpSession();
        mockMvc.perform(post("/profile/change").param("userId", String.valueOf(user.id())).session(newSession))
                .andExpect(status().is3xxRedirection());
        return newSession;
    }

    @Test
    void elAuditorEntraDirectamenteEnSuVista() throws Exception {
        mockMvc.perform(get("/home").session(session)).andExpect(redirectedUrl("/audit"));
        mockMvc.perform(get("/audit").session(session)).andExpect(redirectedUrl("/audit/log"));
    }

    @Test
    void losDemasNoPuedenVerLaVistaDelAuditor() throws Exception {
        for (UserDto user : List.of(admin, empleado, cliente)) {
            MockHttpSession other = as(user);
            mockMvc.perform(get("/audit/log").session(other)).andExpect(status().isForbidden());
            mockMvc.perform(get("/audit/summary").session(other)).andExpect(status().isForbidden());
            mockMvc.perform(post("/audit/export").param("format", "CSV").session(other))
                    .andExpect(status().isForbidden());
        }
        verifyNoInteractions(auditService);
    }

    @Test
    void alEntrarSeVeElMesEnCurso() throws Exception {
        mockMvc.perform(get("/audit/log").session(session))
                .andExpect(redirectedUrl("/audit/log?from=2026-11-01&to=2026-11-18"));
    }

    @Test
    void sinFiltrosMuestraLaPrimeraPaginaDeLoMasReciente() throws Exception {
        mockMvc.perform(get("/audit/log").session(session).param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(view().name(AuditController.LOG_VIEW))
                .andExpect(model().attribute("sortProperty", "occurredAt"))
                .andExpect(model().attribute("sortDirection", "desc"))
                .andExpect(model().attribute("invalidRange", false))
                .andExpect(model().attribute("filterParams", Map.of()))
                .andExpect(model().attribute("actors", List.of(CARLA)))
                // La ventana de exportar empieza con el mes en curso y el registro marcado
                .andExpect(model().attribute("exportRange", ESTE_MES))
                .andExpect(model().attribute("exportView", "log"))
                .andExpect(model().attributeExists("entries", "page", "roles", "modules",
                        "actionsByModule", "formats", "exportSections", "pageSizes"));

        verify(auditService).search(AuditFilter.NONE,
                PageRequest.of(0, WebConfig.DEFAULT_PAGE_SIZE, AuditController.DEFAULT_SORT));
    }

    @Test
    void losFiltrosLaPaginaYElOrdenLleganAlServicio() throws Exception {
        mockMvc.perform(get("/audit/log").session(session)
                        .param("from", "2026-11-01").param("to", "2026-11-30")
                        .param("actor", CARLA).param("role", "CLIENT").param("module", "BOOKINGS")
                        .param("action", "BOOKING_CREATED")
                        .param("page", "2").param("size", "25").param("sort", "actor,asc"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("sortProperty", "actor"))
                .andExpect(model().attribute("sortDirection", "asc"))
                .andExpect(model().attribute("exportRange",
                        new DateRange(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30))));

        verify(auditService).search(
                new AuditFilter(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), 3L, ActorRole.CLIENT,
                        AuditModule.BOOKINGS, AuditAction.BOOKING_CREATED),
                PageRequest.of(1, 25, Sort.by(Sort.Direction.ASC, "actor")));
    }

    @Test
    void unSeudonimoQueNoEsDeNadieNoEncuentraNada() throws Exception {
        when(auditService.actorId("U-FFFFFFFF")).thenReturn(Optional.empty());

        mockMvc.perform(get("/audit/log").session(session).param("actor", "U-FFFFFFFF"))
                .andExpect(status().isOk());

        verify(auditService).search(eq(new AuditFilter(null, null, AuditController.NOBODY, null, null, null)), any());
    }

    @Test
    void unRangoQueAcabaAntesDeEmpezarSeIgnoraYSeAvisa() throws Exception {
        mockMvc.perform(get("/audit/log").session(session).param("from", "2026-11-30").param("to", "2026-11-01"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("invalidRange", true))
                .andExpect(model().attribute("exportRange", ESTE_MES));

        verify(auditService).search(eq(AuditFilter.NONE), any());
    }

    @Test
    void unaColumnaQueNoSePuedeOrdenarUsaElOrdenPorDefecto() throws Exception {
        mockMvc.perform(get("/audit/log").session(session).param("sort", "details,asc"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("sortProperty", "occurredAt"));

        verify(auditService).search(AuditFilter.NONE,
                PageRequest.of(0, WebConfig.DEFAULT_PAGE_SIZE, AuditController.DEFAULT_SORT));
    }

    @Test
    void unFiltroQueNoExisteEsUnaPeticionIncorrecta() throws Exception {
        mockMvc.perform(get("/audit/log").session(session).param("module", "NOPE"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void exportaComoDescargaLoMarcadoDelPeriodoConLosFiltrosYElOrdenDelRegistro() throws Exception {
        DateRange octubre = new DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));
        ExportRequest expected = new ExportRequest(octubre,
                new AuditFilter(octubre.from(), octubre.to(), 3L, null, AuditModule.ECONOMIC, null),
                Sort.by(Sort.Direction.ASC, "module"), Set.of(ExportSection.LOG, ExportSection.ECONOMIC),
                ExportFormat.XLSX);
        when(auditService.export(eq(expected), any())).thenReturn(
                new AuditExport("auditoria-2026-10-01_2026-10-31.xlsx", ExportFormat.XLSX, new byte[]{1, 2, 3}, 3));

        mockMvc.perform(post("/audit/export").session(session).param("format", "XLSX")
                        .param("from", "2026-10-01").param("to", "2026-10-31")
                        .param("sections", "LOG", "ECONOMIC")
                        .param("actor", CARLA).param("module", "ECONOMIC").param("sort", "module,asc"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(ExportFormat.XLSX.contentType()))
                .andExpect(header().string("Content-Disposition",
                        org.hamcrest.Matchers.startsWith("attachment; filename=\"auditoria-2026-10-01_2026-10-31.xlsx\"")))
                .andExpect(content().bytes(new byte[]{1, 2, 3}));

        verify(auditService).export(eq(expected), any(Locale.class));
    }

    @Test
    void sinFechasNiOrdenSeExportaElMesEnCursoComoSeVeLaTabla() throws Exception {
        when(auditService.export(any(), any())).thenReturn(
                new AuditExport("auditoria.pdf", ExportFormat.PDF, new byte[0], 0));

        mockMvc.perform(post("/audit/export").session(session).param("format", "PDF").param("sections", "USAGE"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(ExportFormat.PDF.contentType()));

        verify(auditService).export(eq(new ExportRequest(ESTE_MES, AuditFilter.NONE, AuditController.DEFAULT_SORT,
                Set.of(ExportSection.USAGE), ExportFormat.PDF)), any());
    }

    @Test
    void siNoHayNadaQueExportarSeVuelveALaPaginaConUnAviso() throws Exception {
        when(auditService.export(any(), any())).thenThrow(new ValidationException("audit.export.nothing"));

        mockMvc.perform(post("/audit/export").session(session).param("format", "CSV")
                        .param("sections", "ECONOMIC").param("view", "summary")
                        .param("from", "2026-10-01").param("to", "2026-10-31"))
                .andExpect(status().isSeeOther())
                .andExpect(redirectedUrl("/audit/summary?from=2026-10-01&to=2026-10-31"))
                .andExpect(flash().attribute("exportErrorKey", "audit.export.nothing"));

        mockMvc.perform(post("/audit/export").session(session).param("format", "XLSX")
                        .param("view", "log").param("module", "ECONOMIC")
                        .param("from", "2026-10-31").param("to", "2026-10-01"))
                .andExpect(redirectedUrl("/audit/log?from=2026-10-31&to=2026-10-01&module=ECONOMIC"))
                .andExpect(flash().attribute("exportErrorKey", "audit.export.invalidRange"));
    }

    @Test
    void unFormatoQueNoExisteEsUnaPeticionIncorrecta() throws Exception {
        mockMvc.perform(post("/audit/export").session(session).param("format", "DOCX"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void elResumenSinFechasEsDelMesEnCurso() throws Exception {
        mockMvc.perform(get("/audit/summary").session(session))
                .andExpect(status().isOk())
                .andExpect(view().name(AuditController.SUMMARY_VIEW))
                .andExpect(model().attribute("range", ESTE_MES))
                .andExpect(model().attribute("invalidRange", false))
                .andExpect(model().attribute("exportView", "summary"))
                .andExpect(model().attribute("exportRange", ESTE_MES));

        verify(auditService).summary(ESTE_MES);
    }

    @Test
    void elResumenDeUnRangoPropio() throws Exception {
        DateRange octubre = new DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));

        mockMvc.perform(get("/audit/summary").session(session).param("from", "2026-10-01").param("to", "2026-10-31"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("range", octubre));

        verify(auditService).summary(octubre);
    }

    @Test
    void unResumenConElRangoAlReversUsaElDePorDefectoYAvisa() throws Exception {
        mockMvc.perform(get("/audit/summary").session(session).param("from", "2026-10-31").param("to", "2026-10-01"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("invalidRange", true))
                .andExpect(model().attribute("range", ESTE_MES));
    }

    @Test
    void elOrdenDelFormularioDeExportarSeInterpreta() {
        assertEquals(Sort.by(Sort.Direction.ASC, "actor"), AuditController.parseSort("actor,asc"));
        assertEquals(Sort.by(Sort.Direction.DESC, "actor"), AuditController.parseSort("actor"));
        assertTrue(AuditController.parseSort(" ").isUnsorted());
        assertEquals(AuditController.DEFAULT_SORT, AuditController.validSort(Sort.by("id; DROP TABLE x")));
    }
}
