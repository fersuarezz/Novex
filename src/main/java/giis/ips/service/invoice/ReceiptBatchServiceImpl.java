package giis.ips.service.invoice;

import giis.ips.domain.model.audit.AuditAction;
import giis.ips.domain.model.audit.AuditActor;
import giis.ips.domain.model.audit.AuditDetails;
import giis.ips.service.audit.AuditLog;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.invoice.BankCode;
import giis.ips.domain.model.invoice.BankResponse;
import giis.ips.domain.model.invoice.BankResponseResult;
import giis.ips.domain.model.invoice.IntakeFile;
import giis.ips.domain.model.invoice.Receipt;
import giis.ips.domain.model.invoice.ReceiptBatch;
import giis.ips.domain.model.invoice.ReceiptBatchDto;
import giis.ips.domain.model.invoice.ReceiptBatchExport;
import giis.ips.domain.model.invoice.ReceiptDto;
import giis.ips.domain.model.invoice.ReceiptStatus;
import giis.ips.domain.model.invoice.ReturnedReceipt;
import giis.ips.domain.model.invoice.SepaDocument;
import giis.ips.domain.model.invoice.SepaMandate;
import giis.ips.domain.model.user.UserDto;
import giis.ips.service.client.ClientDao;
import giis.ips.service.user.UserDao;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(rollbackFor = ApplicationException.class)
public class ReceiptBatchServiceImpl implements ReceiptBatchService {

    private final static Logger logger = LoggerFactory.getLogger(ReceiptBatchServiceImpl.class);

    static final int MAX_FILE_NAME_LENGTH = 255;

    private final ReceiptDao receiptDao;
    private final InvoiceDao invoiceDao;
    private final InvoiceService invoiceService;
    private final ClientDao clientDao;
    private final UserDao userDao;
    private final SepaMandateRenderer renderer;
    private final BankResponseReader responseReader;
    private final Clock clock;
    private final AuditLog auditLog;

    @Override
    @Transactional(readOnly = true)
    public List<ReceiptBatchDto> listBatches() {
        return receiptDao.findBatches().stream()
                .map(batch -> new ReceiptBatchDto(batch,
                        invoiceService.listByIds(receiptDao.findIdsByBatch(batch.id())),
                        receiptDao.findIntakeByBatch(batch.id()).orElse(null)))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, String> bankCodes(Collection<Long> clientIds) {
        return clientDao.getIbans(clientIds).entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> BankCode.of(entry.getValue())));
    }

    @Override
    public ReceiptBatchExport createBatch(List<Long> receiptIds, boolean includeReclaimed)
            throws ApplicationException {
        logger.info("Exporting a batch with receipts {} (reclaimed included: {})", receiptIds, includeReclaimed);

        Set<Long> ids = new LinkedHashSet<>(receiptIds);
        if (ids.isEmpty() && !includeReclaimed)
            throw new ValidationException("receipt.noneSelected");
        List<Receipt> receipts = ids.isEmpty() ? List.of() : receiptDao.findByIds(ids);
        if (receipts.size() != ids.size())
            throw new NotFoundException("receipt.notFound");
        if (receipts.stream().anyMatch(receipt -> receipt.status() != ReceiptStatus.GENERATED
                || receipt.batchId() != null))
            throw new ValidationException("receipt.alreadyInBatch");

        Map<Long, String> banks = receipts.isEmpty() ? Map.of()
                : bankCodes(receipts.stream().map(Receipt::clientId).collect(Collectors.toSet()));
        Set<String> batchBanks = receipts.stream()
                .map(receipt -> banks.get(receipt.clientId()))
                .collect(Collectors.toCollection(TreeSet::new));
        if (batchBanks.size() > 1)
            throw new ValidationException("receipt.differentBanks", String.join(", ", batchBanks));

        // Las reemisiones de los reclamados entran en el lote sea cual sea su entidad
        List<ReceiptDto> reissues = new ArrayList<>();
        if (includeReclaimed) {
            for (Receipt reclaimed : receiptDao.findReclaimedWithoutReissue())
                reissues.add(invoiceService.generateReissue(reclaimed.id()));
        }
        if (ids.isEmpty() && reissues.isEmpty())
            throw new ValidationException("receipt.noneSelected");
        Map<Long, String> allBanks = banks;
        if (!reissues.isEmpty()) {
            reissues.forEach(reissue -> ids.add(reissue.id()));
            Map<Long, String> reissueBanks =
                    bankCodes(reissues.stream().map(ReceiptDto::clientId).collect(Collectors.toSet()));
            allBanks = new HashMap<>(banks);
            allBanks.putAll(reissueBanks);
            if (batchBanks.isEmpty())
                batchBanks.add(new TreeSet<>(reissueBanks.values()).first());
        }

        long batchId = receiptDao.insertBatch(batchBanks.iterator().next());
        // Si otro lote se ha llevado alguno entretanto, no se asignan todos y se deshace el lote
        if (receiptDao.assignBatch(ids, batchId) != ids.size())
            throw new ValidationException("receipt.alreadyInBatch");

        List<ReceiptDto> batchReceipts = invoiceService.listByIds(ids);
        auditLog.record(AuditActor.CURRENT_USER, AuditAction.RECEIPT_BATCH_EXPORTED, batchId, AuditDetails.of(
                "bankCode", batchBanks.iterator().next(),
                "receiptIds", List.copyOf(ids),
                "total", batchReceipts.stream().map(ReceiptDto::total).reduce(java.math.BigDecimal.ZERO,
                        java.math.BigDecimal::add)));
        Set<Long> clientIds = allBanks.keySet();
        Map<Long, String> debtorNames = userDao.getByIds(clientIds).stream()
                .collect(Collectors.toMap(UserDto::id, user -> user.name() + " " + user.surname()));
        Map<Long, String> ibans = clientDao.getIbans(clientIds);

        List<SepaDocument> documents = batchReceipts.stream()
                .map(receipt -> new SepaDocument(receipt.id(),
                        String.format("lote-%d-recibo-%d.pdf", batchId, receipt.id()),
                        renderer.render(new SepaMandate(batchId, receipt, debtorNames.get(receipt.clientId()),
                                ibans.get(receipt.clientId())))))
                .toList();
        return new ReceiptBatchExport(batchId, documents);
    }

    @Override
    public BankResponseResult registerResponse(String fileName, byte[] content) throws ApplicationException {
        BankResponse response = responseReader.read(fileName, content);
        if (fileName.length() > MAX_FILE_NAME_LENGTH)
            throw new ValidationException("receipt.response.fileNameTooLong", MAX_FILE_NAME_LENGTH);
        long batchId = response.batchId();
        logger.info("Registering the bank response {} to batch {}", fileName, batchId);

        ReceiptBatch batch = receiptDao.findBatch(batchId)
                .orElseThrow(() -> new NotFoundException("receipt.batch.notFound", batchId));
        if (receiptDao.findIntakeByBatch(batchId).isPresent())
            throw new ValidationException("receipt.response.alreadyRegistered", batchId);
        Set<Long> batchReceipts = new HashSet<>(receiptDao.findIdsByBatch(batchId));
        Set<Long> returnedIds = response.returned().stream()
                .map(ReturnedReceipt::receiptId)
                .collect(Collectors.toCollection(TreeSet::new));
        List<String> unknown = returnedIds.stream()
                .filter(id -> !batchReceipts.contains(id))
                .map(String::valueOf)
                .toList();
        if (!unknown.isEmpty())
            throw new ValidationException("receipt.response.notInBatch", String.join(", ", unknown), batchId);

        long intakeId = receiptDao.insertIntake(batchId, batch.bankCode(), LocalDate.now(clock),
                new IntakeFile(fileName, content));
        // Si alguno ya no está emitido es que otra respuesta se ha adelantado, y se deshace todo
        for (ReturnedReceipt returned : response.returned()) {
            if (!receiptDao.returnReceipt(returned.receiptId(), batchId, returned.reason()))
                throw new ValidationException("receipt.response.alreadyRegistered", batchId);
        }
        invoiceDao.markRejected(returnedIds, intakeId);
        int collected = receiptDao.collectIssued(batchId);
        auditLog.record(AuditActor.CURRENT_USER, AuditAction.BANK_RESPONSE_REGISTERED, batchId, AuditDetails.of(
                "fileName", fileName,
                "intakeId", intakeId,
                "collected", collected,
                "returned", returnedIds.size(),
                "returnedReceiptIds", returnedIds.isEmpty() ? null : List.copyOf(returnedIds),
                "returnReasons", response.returned().isEmpty() ? null : response.returned().stream()
                        .map(r -> r.receiptId() + ": " + r.reason()).toList()));
        return new BankResponseResult(batchId, collected, returnedIds.size());
    }

    @Override
    @Transactional(readOnly = true)
    public IntakeFile getResponseFile(long batchId) throws NotFoundException {
        return receiptDao.findIntakeFile(batchId)
                .orElseThrow(() -> new NotFoundException("receipt.response.notFound", batchId));
    }

    @Override
    public Set<String> responseFormats() {
        return responseReader.supportedExtensions();
    }
}
