package giis.ips.service.audit;

import giis.ips.domain.model.audit.summary.FacilityOccupancyDto;
import giis.ips.domain.model.audit.summary.FeeStatusDto;
import giis.ips.domain.model.audit.summary.RepairStatsDto;
import giis.ips.domain.model.audit.summary.TicketStatsDto;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.ticket.TicketType;
import jakarta.annotation.Nullable;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Cifras para los resúmenes del auditor que el dashboard no calcula. Las incidencias cuentan como en el dashboard:
 * se resuelven desde su primer evento hasta {@code closed_at}. Con {@code type} nulo, de todos los tipos.
 */
public interface AuditSummaryDao {

    /** Cuotas de cursos con fecha de valor en el rango, por estado del recibo. Solo los estados con alguna. */
    List<FeeStatusDto> feesByReceiptStatus(DateRange range);

    /** Todas las incidencias (del tipo, si se da). {@code id} nulo y {@code name} vacío. */
    TicketStatsDto ticketTotals(DateRange range, @Nullable TicketType type);

    /** Por tipo, solo los tipos con alguna. {@code name} es el nombre del tipo. */
    List<TicketStatsDto> ticketsByType(DateRange range, @Nullable TicketType type);

    /** Por instalación, solo las que tienen alguna, por nombre. */
    List<TicketStatsDto> ticketsByFacility(DateRange range, @Nullable TicketType type);

    /**
     * Por empleado asignado, solo los que tienen alguna, por nombre. {@code opened} no se reparte (la abre quien la
     * reporta) y vale 0. Las que no tienen asignado no aparecen.
     */
    List<TicketStatsDto> ticketsByAssignee(DateRange range, @Nullable TicketType type);

    /**
     * Órdenes de reparación por instalación, solo las que tienen alguna cifra en el rango, por nombre.
     *
     * @param now las órdenes cuyo fin aún no ha llegado no cuentan como terminadas
     */
    List<RepairStatsDto> repairsByFacility(DateRange range, LocalDateTime now);

    /**
     * Por el empleado que las abrió, solo los que tienen alguna cifra, por nombre. Las reservas canceladas no se
     * reparten y valen 0.
     */
    List<RepairStatsDto> repairsByEmployee(DateRange range, LocalDateTime now);

    /**
     * Uso de cada instalación reservable, incluidas las que no se usaron, por nombre: reservas y horas con alguna
     * reserva. {@code occupancy} va nulo: se calcula con el horario del club.
     */
    List<FacilityOccupancyDto> bookingsByFacility(DateRange range);
}
