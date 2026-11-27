package giis.ips.service.ticket;

import giis.ips.domain.exception.ForbiddenException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.repair.RepairOrderDto;
import giis.ips.domain.model.ticket.NewTicketDto;
import giis.ips.domain.model.ticket.TicketDetailDto;
import giis.ips.domain.model.ticket.TicketDto;
import giis.ips.domain.model.ticket.TicketFilter;
import giis.ips.domain.model.ticket.TicketStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface TicketService {
    long report(long employeeId, NewTicketDto newTicket) throws ValidationException;
    List<TicketDto> getTicketsVisibleTo(long employeeId);
    Page<TicketDto> getTicketsPageVisibleTo(long employeeId, TicketFilter filter, Pageable pageable);
    TicketDetailDto getEventsFromTicket(long employeeId, long ticketId) throws NotFoundException;
    void comment(long employeeId, long ticketId, String comment) throws NotFoundException, ValidationException;
    void close(long employeeId, long ticketId, String comment) throws ForbiddenException, NotFoundException, ValidationException;
    void requestInfo(long employeeId, long ticketId, String comment) throws ForbiddenException, NotFoundException, ValidationException;
    void reassignOpenTicketsOf(long employeeId) throws ValidationException;
    void adminReassign(long adminId, long ticketId, Long newAssigneeId) throws ForbiddenException, NotFoundException, ValidationException;
    void adminChangeStatus(long adminId, long ticketId, TicketStatus newStatus) throws ForbiddenException, NotFoundException, ValidationException;

    /**
     * El asignado abre una orden de reparación: la instalación queda bloqueada desde el inicio hasta el fin
     * estimado, que se calcula en tiempo hábil, y se cancelan sus reservas en ese periodo. Al llegar al fin estimado
     * la orden termina sola.
     *
     * @param startsAt inicio; si ya ha pasado (dentro del minuto actual) empieza ahora
     * @return cuántas reservas se han cancelado
     */
    int openRepairOrder(long employeeId, long ticketId, LocalDateTime startsAt, Integer estimatedHours, String actions) throws ForbiddenException, NotFoundException, ValidationException;

    int extendRepairOrder(long employeeId, long ticketId, Integer estimatedHours) throws ForbiddenException, NotFoundException, ValidationException;

    int previewOpenRepairOrder(long employeeId, long ticketId, LocalDateTime startsAt, Integer estimatedHours, String actions) throws ForbiddenException, NotFoundException, ValidationException;

    int previewExtendRepairOrder(long employeeId, long ticketId, Integer estimatedHours) throws ForbiddenException, NotFoundException, ValidationException;

    /**
     * El asignado o un administrador cierra antes de tiempo la orden en curso o programada y la instalación se
     * desbloquea.
     */
    void closeRepairOrder(long employeeId, long ticketId) throws ForbiddenException, NotFoundException, ValidationException;

    /**
     * Orden de la incidencia que aún no ha terminado: en curso o programada.
     */
    Optional<RepairOrderDto> getCurrentRepairOrder(long ticketId);

    /**
     * Incidencias "En reparación": con una orden en curso ahora.
     */
    Set<Long> getTicketIdsInRepair();
}
