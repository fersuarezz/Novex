package giis.ips.domain.model.ticket.event;

import giis.ips.domain.model.ticket.TicketType;

public record TicketEventDto(
        TicketType type,
        long facilityId,
        long employeeId,
        String description,
        Long poolMeasurementId
) {
    public TicketEventDto {
        description = description == null ? "" : description.trim();
    }
}
