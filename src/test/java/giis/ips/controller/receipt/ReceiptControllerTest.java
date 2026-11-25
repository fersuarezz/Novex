package giis.ips.controller.receipt;

import giis.ips.config.WebConfig;
import giis.ips.controller.profile.ProfileController;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.invoice.NotGeneratedReceiptDto;
import giis.ips.domain.model.invoice.ReceiptDto;
import giis.ips.domain.model.invoice.ReceiptStatus;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.security.ProfileSession;
import giis.ips.security.LoginInterceptor;
import giis.ips.security.LoginSettings;
import giis.ips.security.RoleInterceptor;
import giis.ips.service.invoice.InvoiceService;
import giis.ips.service.invoice.ReceiptBatchService;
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
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(controllers = {ReceiptController.class, ProfileController.class})
@Import({WebConfig.class, RoleInterceptor.class, LoginInterceptor.class, LoginSettings.class, ProfileSession.class, ReceiptControllerTest.FixedClock.class})
class ReceiptControllerTest {

    private static final LocalDate HOY = LocalDate.of(2026, 10, 29);

    @TestConfiguration
    static class FixedClock {
        @Bean
        Clock clock() {
            return Clock.fixed(HOY.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private InvoiceService invoiceService;

    @MockitoBean
    private ReceiptBatchService batchService;

    private final UserDto admin = new UserDto(1, "Laura", "García López", true);
    private final UserDto empleado = new UserDto(2, "Carlos", "Martínez Ruiz", true);
    private final UserDto cliente = new UserDto(3, "Sergio", "Ramos Iglesias", true);
    private final UserDto antiguo = new UserDto(4, "Ana", "Pérez Gil", false);

    @BeforeEach
    void setUp() throws NotFoundException {
        when(userService.listActiveUsers()).thenReturn(List.of(admin, empleado, cliente));
        when(userService.changeToUser(1)).thenReturn(admin);
        when(userService.getRoles(1)).thenReturn(Set.of(Role.ADMIN));
        when(userService.changeToUser(2)).thenReturn(empleado);
        when(userService.getRoles(2)).thenReturn(Set.of(Role.EMPLOYEE));
        when(userService.changeToUser(3)).thenReturn(cliente);
        when(userService.getRoles(3)).thenReturn(Set.of(Role.CLIENT));
        when(invoiceService.listClients()).thenReturn(List.of(antiguo, cliente));
        when(invoiceService.listActiveClients()).thenReturn(List.of(cliente));
        when(batchService.bankCodes(List.of(4L, 3L))).thenReturn(Map.of(4L, "0049", 3L, "2100"));
        when(invoiceService.returnSurcharge()).thenReturn(new BigDecimal("0.05"));
    }

    @Test
    void sinFiltrosSeMuestranLosRecibosDelMesActual() throws Exception {
        List<ReceiptDto> recibos = List.of(recibo(7L, 3L));
        when(invoiceService.search(YearMonth.of(2026, 10), null)).thenReturn(recibos);

        mockMvc.perform(get("/receipts"))
                .andExpect(status().isOk())
                .andExpect(view().name("receipts/index"))
                .andExpect(model().attribute("receipts", recibos))
                .andExpect(model().attribute("month", YearMonth.of(2026, 10)))
                .andExpect(model().attributeExists("batches"))
                .andExpect(model().attribute("bankCodes", Map.of(4L, "0049", 3L, "2100")))
                .andExpect(model().attribute("clients", List.of(antiguo, cliente)))
                .andExpect(model().attribute("activeClients", List.of(cliente)))
                .andExpect(model().attribute("clientNames", Map.of(4L, "Ana Pérez Gil", 3L, "Sergio Ramos Iglesias")));
    }

    @Test
    void elRecargoPorDevolucionSePasaEnPorcentaje() throws Exception {
        mockMvc.perform(get("/receipts"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("returnSurchargePercent", "5"));
    }

    @Test
    void agrupaPorEntidadLosRecibosGeneradosParaExportarLotes() throws Exception {
        ReceiptDto deAna = recibo(7L, 4L);
        ReceiptDto deSergio = recibo(8L, 3L);
        ReceiptDto otroDeAna = recibo(9L, 4L);
        when(invoiceService.listByStatus(ReceiptStatus.GENERATED)).thenReturn(List.of(deAna, deSergio, otroDeAna));

        mockMvc.perform(get("/receipts"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("pendingByBank",
                        Map.of("0049", List.of(deAna, otroDeAna), "2100", List.of(deSergio))));
    }

    @Test
    void pasaLasReemisionesSinGenerarParaGenerarlasEnGenerarRecibos() throws Exception {
        NotGeneratedReceiptDto reemision = new NotGeneratedReceiptDto(3L, HOY, LocalDate.of(2026, 9, 1), 6L, 1,
                new BigDecimal("1.50"), List.of());
        when(invoiceService.listPendingReissues()).thenReturn(List.of(reemision));

        mockMvc.perform(get("/receipts"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("pendingReissues", List.of(reemision)));
    }

    @Test
    void pasaTodosLosDevueltosDelSistemaParaReclamarlosEnRecibosIncorrientes() throws Exception {
        ReceiptDto deAna = recibo(8L, 4L);
        ReceiptDto deSergio = recibo(9L, 3L);
        when(invoiceService.listByStatus(ReceiptStatus.RETURNED)).thenReturn(List.of(deAna, deSergio));

        mockMvc.perform(get("/receipts"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("returnedReceipts", List.of(deAna, deSergio)));
    }

    @Test
    void delegaEnElServicioLaBusquedaDeRecibosNoGenerados() throws Exception {
        NotGeneratedReceiptDto deSergio = new NotGeneratedReceiptDto(3L, HOY, HOY.withDayOfMonth(1), null, 0, null,
                List.of());
        NotGeneratedReceiptDto deAna = new NotGeneratedReceiptDto(4L, HOY, HOY.withDayOfMonth(1), null, 0, null,
                List.of());
        when(invoiceService.listNotGenerated()).thenReturn(List.of(deSergio, deAna));
        when(invoiceService.searchNotGenerated(YearMonth.of(2026, 10), 4L)).thenReturn(List.of(deAna));

        mockMvc.perform(get("/receipts").param("month", "2026-10").param("clientId", "4"))
                .andExpect(model().attribute("notGeneratedReceipts", List.of(deAna)))
                .andExpect(model().attribute("notGeneratedByClient", Map.of(3L, deSergio, 4L, deAna)));
    }

    @Test
    void filtraPorMesYCliente() throws Exception {
        mockMvc.perform(get("/receipts").param("month", "2026-09").param("clientId", "3"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("month", YearMonth.of(2026, 9)))
                .andExpect(model().attribute("clientId", 3L));

        verify(invoiceService).search(YearMonth.of(2026, 9), 3L);
    }

    @Test
    void conLosFiltrosVaciosNoSeAplicaElMesActual() throws Exception {
        mockMvc.perform(get("/receipts").param("month", "").param("clientId", "3"))
                .andExpect(status().isOk());

        verify(invoiceService).search(null, 3L);
    }

    @Test
    void elEmpleadoYElClienteNoVenLosRecibos() throws Exception {
        for (String userId : List.of("2", "3")) {
            MockHttpSession session = new MockHttpSession();
            mockMvc.perform(post("/profile/change").param("userId", userId).session(session))
                    .andExpect(status().is3xxRedirection());

            mockMvc.perform(get("/receipts").session(session)).andExpect(status().isForbidden());
        }
        verify(invoiceService, never()).search(any(), any());
        verify(invoiceService, never()).listByStatus(ReceiptStatus.RETURNED);
    }

    private static ReceiptDto recibo(long id, long clienteId) {
        return new ReceiptDto(id, clienteId, HOY, HOY.withDayOfMonth(1), null, ReceiptStatus.GENERATED, null,
                null, 0, null, List.of());
    }
}
