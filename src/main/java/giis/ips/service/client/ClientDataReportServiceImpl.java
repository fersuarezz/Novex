package giis.ips.service.client;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.model.client.ClientDataReport;
import giis.ips.service.booking.BookingService;
import giis.ips.service.course.CourseService;
import giis.ips.service.invoice.InvoiceService;
import giis.ips.service.pass.PassService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ClientDataReportServiceImpl implements ClientDataReportService {

    private final ClientService clientService;
    private final BookingService bookingService;
    private final CourseService courseService;
    private final PassService passService;
    private final InvoiceService invoiceService;

    public ClientDataReportServiceImpl(ClientService clientService, BookingService bookingService,
                                       CourseService courseService, PassService passService,
                                       InvoiceService invoiceService) {
        this.clientService = clientService;
        this.bookingService = bookingService;
        this.courseService = courseService;
        this.passService = passService;
        this.invoiceService = invoiceService;
    }

    @Override
    public ClientDataReport getReport(long clientId) throws ApplicationException {
        return new ClientDataReport(clientService.getProfile(clientId), bookingService.listMine(clientId),
                courseService.listMine(clientId), passService.getPasses(clientId),
                invoiceService.listByClient(clientId));
    }
}
