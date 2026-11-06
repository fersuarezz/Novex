package giis.ips.controller.receipt;

import giis.ips.controller.MessageResponse;
import giis.ips.domain.exception.ApplicationException;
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
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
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
        String total = String.format(locale, "%,.2f €", receipt.total());
        return new MessageResponse(messageSource.getMessage("receipt.generated",
                new Object[]{receipt.id(), receipt.lines().size(), total}, locale));
    }

    /**
     * Crea el lote con los recibos y devuelve en un ZIP la orden SEPA de cada uno.
     */
    @PostMapping("/batches")
    public ResponseEntity<byte[]> createBatch(@RequestBody NewBatchRequest request)
            throws ApplicationException, IOException {
        ReceiptBatchExport export = batchService.createBatch(request.receiptIds());
        return ResponseEntity.status(HttpStatus.CREATED)
                .contentType(ZIP)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("lote-" + export.batchId() + ".zip").build().toString())
                .header(BATCH_HEADER, String.valueOf(export.batchId()))
                .body(zip(export));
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
