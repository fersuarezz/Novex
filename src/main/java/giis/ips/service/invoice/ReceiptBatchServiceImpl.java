package giis.ips.service.invoice;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.invoice.BankCode;
import giis.ips.domain.model.invoice.Receipt;
import giis.ips.domain.model.invoice.ReceiptBatchDto;
import giis.ips.domain.model.invoice.ReceiptBatchExport;
import giis.ips.domain.model.invoice.ReceiptDto;
import giis.ips.domain.model.invoice.ReceiptStatus;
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

import java.util.Collection;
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

    private final ReceiptDao receiptDao;
    private final InvoiceService invoiceService;
    private final ClientDao clientDao;
    private final UserDao userDao;
    private final SepaMandateRenderer renderer;

    @Override
    @Transactional(readOnly = true)
    public List<ReceiptBatchDto> listBatches() {
        return receiptDao.findBatches().stream()
                .map(batch -> new ReceiptBatchDto(batch,
                        invoiceService.listByIds(receiptDao.findIdsByBatch(batch.id()))))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, String> bankCodes(Collection<Long> clientIds) {
        return clientDao.getIbans(clientIds).entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> BankCode.of(entry.getValue())));
    }

    @Override
    public ReceiptBatchExport createBatch(List<Long> receiptIds) throws ApplicationException {
        logger.info("Exporting a batch with receipts {}", receiptIds);

        Set<Long> ids = new LinkedHashSet<>(receiptIds);
        if (ids.isEmpty())
            throw new ValidationException("receipt.noneSelected");
        List<Receipt> receipts = receiptDao.findByIds(ids);
        if (receipts.size() != ids.size())
            throw new NotFoundException("receipt.notFound");
        if (receipts.stream().anyMatch(receipt -> receipt.status() != ReceiptStatus.GENERATED
                || receipt.batchId() != null))
            throw new ValidationException("receipt.alreadyInBatch");

        Map<Long, String> banks = bankCodes(receipts.stream().map(Receipt::clientId).collect(Collectors.toSet()));
        Set<String> batchBanks = receipts.stream()
                .map(receipt -> banks.get(receipt.clientId()))
                .collect(Collectors.toCollection(TreeSet::new));
        if (batchBanks.size() > 1)
            throw new ValidationException("receipt.differentBanks", String.join(", ", batchBanks));

        long batchId = receiptDao.insertBatch(batchBanks.iterator().next());
        // Si otro lote se ha llevado alguno entretanto, no se asignan todos y se deshace el lote
        if (receiptDao.assignBatch(ids, batchId) != ids.size())
            throw new ValidationException("receipt.alreadyInBatch");

        List<ReceiptDto> batchReceipts = invoiceService.listByIds(ids);
        Set<Long> clientIds = banks.keySet();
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
}
