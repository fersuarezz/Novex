package giis.ips.controller.receipt;

import giis.ips.domain.model.invoice.NotGeneratedReceiptDto;
import giis.ips.domain.model.invoice.ReceiptDto;
import giis.ips.domain.model.invoice.ReceiptStatus;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.security.RequiresRole;
import giis.ips.service.invoice.InvoiceService;
import giis.ips.service.invoice.ReceiptBatchService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.context.request.WebRequest;

import java.time.Clock;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/receipts")
@RequiresRole(Role.ADMIN)
public class ReceiptController {

    private static final String VIEW_LIST = "receipts/index";

    private final InvoiceService invoiceService;
    private final ReceiptBatchService batchService;
    private final Clock clock;

    public ReceiptController(InvoiceService invoiceService, ReceiptBatchService batchService, Clock clock) {
        this.invoiceService = invoiceService;
        this.batchService = batchService;
        this.clock = clock;
    }

    @GetMapping
    public String list(@RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth month,
                       @RequestParam(required = false) Long clientId,
                       WebRequest request, Model model) {
        if (request.getParameterMap().isEmpty()) {
            month = YearMonth.now(clock);
        }
        List<UserDto> clients = invoiceService.listClients();
        List<ReceiptDto> pending = invoiceService.listByStatus(ReceiptStatus.GENERATED);

        model.addAttribute("receipts", invoiceService.search(month, clientId));
        model.addAttribute("notGeneratedReceipts", invoiceService.searchNotGenerated(month, clientId));
        model.addAttribute("notGeneratedByClient", invoiceService.listNotGenerated().stream()
                .collect(Collectors.toMap(NotGeneratedReceiptDto::clientId, Function.identity())));
        model.addAttribute("month", month);
        model.addAttribute("clientId", clientId);
        model.addAttribute("clients", clients);
        model.addAttribute("activeClients", invoiceService.listActiveClients());
        model.addAttribute("clientNames", clients.stream()
                .collect(Collectors.toMap(UserDto::id, client -> client.name() + " " + client.surname())));
        Map<Long, String> bankCodes = batchService.bankCodes(clients.stream().map(UserDto::id).toList());
        model.addAttribute("bankCodes", bankCodes);
        model.addAttribute("pendingByBank", pending.stream()
                .collect(Collectors.groupingBy(receipt -> bankCodes.get(receipt.clientId()), TreeMap::new,
                        Collectors.toList())));
        model.addAttribute("returnedReceipts", invoiceService.listByStatus(ReceiptStatus.RETURNED));
        model.addAttribute("pendingReissues", invoiceService.listPendingReissues());
        model.addAttribute("batches", batchService.listBatches());
        model.addAttribute("responseFormats", batchService.responseFormats());
        model.addAttribute("returnSurchargePercent",
                invoiceService.returnSurcharge().movePointRight(2).stripTrailingZeros().toPlainString());
        return VIEW_LIST;
    }
}
