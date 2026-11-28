package giis.ips.domain.model.client;

import giis.ips.domain.model.booking.ClientBookingDto;
import giis.ips.domain.model.course.ClientCourseDto;
import giis.ips.domain.model.invoice.ReceiptDto;
import giis.ips.domain.model.pass.PassDto;

import java.util.List;

/**
 * Todo lo que el club guarda de un socio, para que lo descargue (derecho de acceso).
 */
public record ClientDataReport(
        ClientProfileDto profile,
        List<ClientBookingDto> bookings,
        List<ClientCourseDto> courses,
        List<PassDto> passes,
        List<ReceiptDto> receipts
) {
}
