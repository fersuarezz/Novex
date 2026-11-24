package giis.ips.service.repair;

import giis.ips.domain.model.repair.RepairOrderDto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface RepairOrderDao {

    /**
     * Bloquea la instalación hasta el fin de la transacción.
     */
    void lockFacility(long facilityId);

    /**
     * Crea una orden.
     *
     * @return identificador de la orden
     */
    long insert(long ticketId, long facilityId, long openedBy, String actions, int estimatedHours,
                LocalDateTime openedAt, LocalDateTime startsAt, LocalDateTime expectedEndAt);

    /**
     * Orden de la incidencia que aún no ha terminado en {@code now}: en curso o programada.
     */
    Optional<RepairOrderDto> findUnfinishedByTicket(long ticketId, LocalDateTime now);

    /**
     * Órdenes de la instalación que la bloquean en algún momento de {@code [from, to)}, ordenadas por inicio.
     */
    List<RepairOrderDto> findBlockingBetween(long facilityId, LocalDateTime from, LocalDateTime to);

    /**
     * Indica si la incidencia tiene una orden en curso en {@code now}: ya ha empezado y aún no ha terminado.
     */
    boolean isInRepair(long ticketId, LocalDateTime now);

    /**
     * Incidencias con una orden en curso en {@code now}.
     */
    Set<Long> findTicketIdsInRepair(LocalDateTime now);

    /**
     * Cambia el tiempo estimado y el fin estimado si la orden aún no ha terminado en {@code now}.
     *
     * @return filas modificadas: 1 si se ha ampliado, 0 si no existe o ya había terminado
     */
    int extend(long id, int estimatedHours, LocalDateTime expectedEndAt, LocalDateTime now);

    /**
     * Cierra la orden si aún no ha terminado.
     *
     * @return filas modificadas: 1 si se ha cerrado, 0 si no existe o ya había terminado
     */
    int close(long id, long closedBy, LocalDateTime closedAt);
}
