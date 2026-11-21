package giis.ips.controller.receipt;

import giis.ips.controller.MessageResponse;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.invoice.BankResponseResult;
import giis.ips.domain.model.invoice.IntakeFile;
import giis.ips.domain.model.invoice.NotGeneratedReceiptDto;
import giis.ips.domain.model.invoice.ReceiptBatchExport;
import giis.ips.domain.model.invoice.ReceiptDto;
import giis.ips.domain.model.invoice.SepaDocument;
import giis.ips.domain.model.user.Role;
import giis.ips.security.RequiresRole;
import giis.ips.service.invoice.InvoiceService;
import giis.ips.service.invoice.ReceiptBatchService;
import org.springframework.context.MessageSource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@RestController
@RequestMapping("/api/receipts")
@RequiresRole(Role.ADMIN)
public class ReceiptRestController {

    static final String BATCH_HEADER = "X-Batch-Id";

    private static final MediaType ZIP = MediaType.parseMediaType("application/zip");

    private final InvoiceService invoiceService;
    private final ReceiptBatchService batchService;
    private final MessageSource messageSource;

    public ReceiptRestController(InvoiceService invoiceService, ReceiptBatchService batchService,
                                 MessageSource messageSource) {
        this.invoiceService = invoiceService;
        this.batchService = batchService;
        this.messageSource = messageSource;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MessageResponse generate(@RequestParam long clientId, Locale locale) throws ApplicationException {
        ReceiptDto receipt = invoiceService.generateReceipt(clientId);
        return new MessageResponse(messageSource.getMessage("receipt.generated",
                new Object[]{receipt.id(), receipt.lines().size(), money(receipt.total(), locale)}, locale));
    }

    /**
     * Reclama un recibo devuelto: pasa a reclamado y su reemisión con recargo queda pendiente de generar.
     */
    @PostMapping("/{receiptId}/reclaim")
    public MessageResponse reclaim(@PathVariable long receiptId, Locale locale) throws ApplicationException {
        NotGeneratedReceiptDto reissue = invoiceService.reclaimReceipt(receiptId);
        return new MessageResponse(messageSource.getMessage("receipt.reclaimed",
                new Object[]{receiptId, money(reissue.total(), locale), money(reissue.surcharge(), locale)}, locale));
    }

    /**
     * Crea el lote con los recibos, y con la reemisión de los reclamados si se pide, y devuelve en un ZIP la orden
     * SEPA de cada uno.
     */
    @PostMapping("/batches")
    public ResponseEntity<byte[]> createBatch(@RequestBody NewBatchRequest request)
            throws ApplicationException, IOException {
        ReceiptBatchExport export = batchService.createBatch(request.receiptIds(), request.includeReclaimed());
        return ResponseEntity.status(HttpStatus.CREATED)
                .contentType(ZIP)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("lote-" + export.batchId() + ".zip").build().toString())
                .header(BATCH_HEADER, String.valueOf(export.batchId()))
                .body(zip(export));
    }

    @PostMapping(value = "/batches/response", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public MessageResponse registerResponse(@RequestParam MultipartFile file, Locale locale)
            throws ApplicationException, IOException {
        BankResponseResult result = batchService.registerResponse(fileName(file), file.getBytes());
        return new MessageResponse(messageSource.getMessage("receipt.responseRegistered",
                new Object[]{result.batchId(), result.collected(), result.returned()}, locale));
    }

    @GetMapping("/batches/{batchId}/response")
    public ResponseEntity<byte[]> responseFile(@PathVariable long batchId) throws NotFoundException {
        IntakeFile file = batchService.getResponseFile(batchId);
        return ResponseEntity.ok()
                .contentType(MediaTypeFactory.getMediaType(file.fileName()).orElse(MediaType.APPLICATION_OCTET_STREAM))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(file.fileName(), StandardCharsets.UTF_8).build().toString())
                .body(file.content());
    }

    private static String money(BigDecimal amount, Locale locale) {
        return String.format(locale, "%,.2f €", amount);
    }

    private static String fileName(MultipartFile file) {
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        return name.substring(Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\')) + 1);
    }

    private static byte[] zip(ReceiptBatchExport export) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            for (SepaDocument document : export.documents()) {
                zip.putNextEntry(new ZipEntry(document.fileName()));
                zip.write(document.content());
                zip.closeEntry();
            }
        }
        return bytes.toByteArray();
    }
}
