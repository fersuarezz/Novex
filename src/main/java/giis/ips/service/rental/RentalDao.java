package giis.ips.service.rental;

import giis.ips.domain.model.rental.RentalDto;
import giis.ips.domain.model.rental.RentalQuoteDto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface RentalDao {

    /**
     * Guarda un alquiler activo de la instalación ese día para la empresa, con los importes del presupuesto.
     *
     * @return identificador del alquiler
     */
    long insert(long facilityId, LocalDate date, long companyId, RentalQuoteDto quote, long paymentId);

    /**
     * Si la instalación tiene un alquiler activo ese día.
     */
    boolean existsActiveOn(long facilityId, LocalDate date);

    /**
     * Días de {@code [from, to]} en los que la instalación tiene un alquiler activo, ordenados.
     */
    List<LocalDate> findActiveDatesBetween(long facilityId, LocalDate from, LocalDate to);

    /**
     * Todos los alquileres, activos y cancelados, del día más lejano al más antiguo.
     */
    List<RentalDto> findAll();

    Optional<RentalDto> findById(long id);

    /**
     * Apunta lo que se descuenta de la fianza de un alquiler activo que aún no se había revisado.
     *
     * @return si se ha revisado; false si ya estaba revisada o el alquiler no está activo
     */
    boolean resolveDeposit(long id, BigDecimal deduction, LocalDateTime resolvedAt);

    /**
     * Alquileres activos de la instalación en los días de {@code [from, to]}, por día.
     */
    List<RentalDto> findActiveBetween(long facilityId, LocalDate from, LocalDate to);

    /**
     * Cancela por la orden de reparación de la incidencia los alquileres activos de la instalación en los días de
     * {@code [from, to]} y marca su pago como devuelto.
     *
     * @return alquileres cancelados
     */
    int cancelByTicket(long facilityId, LocalDate from, LocalDate to, long ticketId, LocalDateTime cancelledAt);
}
