package giis.ips.controller.receipt;

import giis.ips.config.WebConfig;
import giis.ips.controller.RestExceptionHandler;
import giis.ips.controller.profile.ProfileController;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.invoice.BankResponseResult;
import giis.ips.domain.model.invoice.IntakeFile;
import giis.ips.domain.model.invoice.InvoiceDto;
import giis.ips.domain.model.invoice.NewInvoiceDto;
import giis.ips.domain.model.invoice.NotGeneratedReceiptDto;
import giis.ips.domain.model.invoice.ReceiptBatchExport;
import giis.ips.domain.model.invoice.ReceiptDto;
import giis.ips.domain.model.invoice.ReceiptStatus;
import giis.ips.domain.model.invoice.SepaDocument;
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
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {ReceiptRestController.class, ProfileController.class})
@Import({WebConfig.class, RoleInterceptor.class, LoginInterceptor.class, LoginSettings.class, ProfileSession.class, RestExceptionHandler.class})
class ReceiptRestControllerTest {

    private static final LocalDate HOY = LocalDate.of(2026, 10, 5);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private InvoiceService invoiceService;

    @MockitoBean
    private ReceiptBatchService batchService;

    private final UserDto admin = new UserDto(1, "Laura", "García López", true);
    private final UserDto cliente = new UserDto(3, "Sergio", "Ramos Iglesias", true);

    @BeforeEach
    void setUp() throws NotFoundException {
        when(userService.listActiveUsers()).thenReturn(List.of(admin, cliente));
        when(userService.changeToUser(1)).thenReturn(admin);
        when(userService.getRoles(1)).thenReturn(Set.of(Role.ADMIN));
        when(userService.changeToUser(3)).thenReturn(cliente);
        when(userService.getRoles(3)).thenReturn(Set.of(Role.CLIENT));
    }

    @Test
    void generarDevuelveCreadoConElResumenDelRecibo() throws Exception {
        when(invoiceService.generateReceipt(3L)).thenReturn(new ReceiptDto(7L, 3L, HOY, HOY.withDayOfMonth(1), null,
                ReceiptStatus.GENERATED, null, null, 0, null, List.of(linea("30.00"), linea("1000.00"))));

        mockMvc.perform(post("/api/receipts").param("clientId", "3").header("Accept-Language", "es"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mensaje").value("Recibo nº 7 generado: 2 líneas, 1.030,00 €"));
    }

    @Test
    void generarSinCuotasPendientesDevuelveElError() throws Exception {
        when(invoiceService.generateReceipt(3L)).thenThrow(new ValidationException("invoice.nothingToBill"));

        mockMvc.perform(post("/api/receipts").param("clientId", "3").header("Accept-Language", "es"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("El cliente no tiene cuotas pendientes de cobro"));
    }

    @Test
    void reclamarDevuelveElResumenDeLaReemisionPendienteDeGenerar() throws Exception {
        when(invoiceService.reclaimReceipt(7L)).thenReturn(new NotGeneratedReceiptDto(3L, HOY, LocalDate.of(2026, 9, 1),
                7L, 1, new BigDecimal("1.50"), List.of(nueva("30.00"))));

        mockMvc.perform(post("/api/receipts/7/reclaim").header("Accept-Language", "es"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Recibo nº 7 reclamado: su reemisión de 31,50 €, con un recargo"
                        + " de 1,50 €, queda sin generar"));
    }

    @Test
    void reclamarUnReciboQueNoEstaDevueltoDevuelveElError() throws Exception {
        when(invoiceService.reclaimReceipt(7L)).thenThrow(new ValidationException("receipt.reclaim.notReturned", 7L));

        mockMvc.perform(post("/api/receipts/7/reclaim").header("Accept-Language", "es"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail")
                        .value("Solo se pueden reclamar los recibos devueltos, y el nº 7 no lo está"));
    }

    @Test
    void reclamarUnReciboQueNoExisteDevuelveNoEncontrado() throws Exception {
        when(invoiceService.reclaimReceipt(99L)).thenThrow(new NotFoundException("receipt.reissue.notFound", 99L));

        mockMvc.perform(post("/api/receipts/99/reclaim").header("Accept-Language", "es"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("No existe el recibo nº 99"));
    }

    @Test
    void crearLoteConRecibosDeDistintosBancosDevuelveElError() throws Exception {
        when(batchService.createBatch(List.of(7L, 8L), false))
                .thenThrow(new ValidationException("receipt.differentBanks", "0049, 2100"));

        mockMvc.perform(post("/api/receipts/batches").header("Accept-Language", "es")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"receiptIds\":[7,8]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Un lote solo puede tener recibos de clientes del mismo banco;"
                        + " los seleccionados son de las entidades 0049, 2100"));
    }

    @Test
    void crearLoteSinRecibosDevuelveElError() throws Exception {
        when(batchService.createBatch(List.of(), false)).thenThrow(new ValidationException("receipt.noneSelected"));

        mockMvc.perform(post("/api/receipts/batches").header("Accept-Language", "es")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("No se ha seleccionado ningún recibo"));
    }

    @Test
    void crearLoteConLosReclamadosPasaLaCasillaAlServicio() throws Exception {
        when(batchService.createBatch(List.of(), true)).thenReturn(new ReceiptBatchExport(4L, List.of(
                new SepaDocument(12L, "lote-4-recibo-12.pdf", "pdf 12".getBytes()))));

        mockMvc.perform(post("/api/receipts/batches")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"receiptIds\":[],\"includeReclaimed\":true}"))
                .andExpect(status().isCreated())
                .andExpect(header().string(ReceiptRestController.BATCH_HEADER, "4"));
    }

    @Test
    void crearLoteDevuelveUnZipConLaOrdenSepaDeCadaRecibo() throws Exception {
        when(batchService.createBatch(List.of(7L, 8L, 7L), false)).thenReturn(new ReceiptBatchExport(3L, List.of(
                new SepaDocument(7L, "lote-3-recibo-7.pdf", "pdf 7".getBytes()),
                new SepaDocument(8L, "lote-3-recibo-8.pdf", "pdf 8".getBytes()))));

        byte[] zip = mockMvc.perform(post("/api/receipts/batches")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"receiptIds\":[7,8,7]}"))
                .andExpect(status().isCreated())
                .andExpect(content().contentType("application/zip"))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"lote-3.zip\""))
                .andExpect(header().string(ReceiptRestController.BATCH_HEADER, "3"))
                .andReturn().getResponse().getContentAsByteArray();

        List<String> ficheros = new ArrayList<>();
        try (ZipInputStream entrada = new ZipInputStream(new ByteArrayInputStream(zip))) {
            for (ZipEntry entry = entrada.getNextEntry(); entry != null; entry = entrada.getNextEntry()) {
                ficheros.add(entry.getName() + "=" + new String(entrada.readAllBytes()));
            }
        }
        assertEquals(List.of("lote-3-recibo-7.pdf=pdf 7", "lote-3-recibo-8.pdf=pdf 8"), ficheros);
    }

    @Test
    void elClienteNoPuedeCrearRecibosNiExportarLotes() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/profile/change").param("userId", "3").session(session));

        mockMvc.perform(post("/api/receipts").param("clientId", "3").session(session))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/receipts/batches").session(session)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"receiptIds\":[7]}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/receipts/7/reclaim").session(session))
                .andExpect(status().isForbidden());

        verify(invoiceService, never()).generateReceipt(anyLong());
        verify(invoiceService, never()).reclaimReceipt(anyLong());
        verify(batchService, never()).createBatch(anyList(), anyBoolean());
    }

    @Test
    void cargarRespuestaDevuelveElResumen() throws Exception {
        byte[] contenido = "{\"batchId\": 3}".getBytes();
        when(batchService.registerResponse("respuesta.json", contenido)).thenReturn(new BankResponseResult(3L, 4, 1));

        mockMvc.perform(multipart("/api/receipts/batches/response")
                        .file(new MockMultipartFile("file", "C:\\banco\\respuesta.json", "application/json", contenido))
                        .header("Accept-Language", "es"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje")
                        .value("Respuesta al lote nº 3 registrada: 4 recibos cobrados y 1 devuelto"));
    }

    @Test
    void cargarRespuestaIncorrectaDevuelveElError() throws Exception {
        when(batchService.registerResponse(eq("respuesta.csv"), any()))
                .thenThrow(new ValidationException("receipt.response.notInBatch", "98, 99", 1234L));

        mockMvc.perform(multipart("/api/receipts/batches/response")
                        .file(new MockMultipartFile("file", "respuesta.csv", "text/csv", "x".getBytes()))
                        .header("Accept-Language", "es"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Los recibos 98, 99 no son del lote nº 1234"));
    }

    @Test
    void cargarRespuestaSinFicheroDevuelveElError() throws Exception {
        mockMvc.perform(multipart("/api/receipts/batches/response"))
                .andExpect(status().isBadRequest());

        verify(batchService, never()).registerResponse(any(), any());
    }

    @Test
    void descargarRespuestaDevuelveElFicheroGuardado() throws Exception {
        when(batchService.getResponseFile(3L)).thenReturn(new IntakeFile("respuesta lote 3.xml", "<xml/>".getBytes()));

        mockMvc.perform(get("/api/receipts/batches/3/response"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/xml"))
                .andExpect(header().string("Content-Disposition", containsString("respuesta%20lote%203.xml")))
                .andExpect(content().bytes("<xml/>".getBytes()));
    }

    @Test
    void descargarRespuestaDeUnLoteSinRespuestaDevuelveNoEncontrado() throws Exception {
        when(batchService.getResponseFile(3L)).thenThrow(new NotFoundException("receipt.response.notFound", 3L));

        mockMvc.perform(get("/api/receipts/batches/3/response").header("Accept-Language", "es"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("El banco todavía no ha respondido al lote nº 3"));
    }

    @Test
    void elClienteNoPuedeCargarNiDescargarRespuestas() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/profile/change").param("userId", "3").session(session));

        mockMvc.perform(multipart("/api/receipts/batches/response").session(session)
                        .file(new MockMultipartFile("file", "respuesta.json", "application/json", "{}".getBytes())))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/receipts/batches/3/response").session(session))
                .andExpect(status().isForbidden());

        verify(batchService, never()).registerResponse(any(), any());
        verify(batchService, never()).getResponseFile(anyLong());
    }

    private static NewInvoiceDto nueva(String importe) {
        return new NewInvoiceDto(HOY, LocalDate.of(2026, 9, 1), YearMonth.of(2026, 9), "Natacion",
                new BigDecimal(importe), Set.of(DayOfWeek.MONDAY), 3L, 1L);
    }

    private static InvoiceDto linea(String importe) {
        return new InvoiceDto(1L, HOY, HOY.withDayOfMonth(1), YearMonth.from(HOY), "Natacion", new BigDecimal(importe),
                Set.of(DayOfWeek.MONDAY), 3L, 1L, 7L, null);
    }
}
