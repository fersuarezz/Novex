package giis.ips.service.rental;

import java.time.LocalDateTime;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.rental.CompanyDto;
import giis.ips.domain.model.rental.NewRentalDto;
import giis.ips.domain.model.rental.RentalDto;
import giis.ips.domain.model.rental.RentalQuoteDto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Alquiler de instalaciones a empresas externas, que hace el administrador por ellas.
 */
public interface RentalService {

    /**
     * Instalaciones que se pueden alquilar: las reservables.
     */
    List<FacilityDto> listRentableFacilities();

    /**
     * Empresas que ya han alquilado alguna vez, para elegirlas sin volver a escribir sus datos.
     */
    List<CompanyDto> listCompanies();

    /**
     * Primer día que se puede alquilar: mañana.
     */
    LocalDate firstRentableDate();

    void checkDate(LocalDate date) throws ValidationException;

    /**
     * Comprueba que la instalación se pueda alquilar ese día y calcula lo que costaría.
     */
    RentalQuoteDto quote(long facilityId, LocalDate date) throws ApplicationException;

    /**
     * Alquila la instalación para una empresa habitual o una nueva, que queda guardada: cancela las reservas de socios
     * de ese día devolviéndoles el uso del bono y compensándoles con usos extra, y registra el pago del alquiler, de
     * esas reservas a precio de uso individual y de la fianza.
     *
     * @return el alquiler creado
     */
    RentalDto rent(NewRentalDto rental) throws ApplicationException;

    List<RentalDto> listRentals();

    /**
     * Revisa la fianza de un alquiler cuyo día ya ha pasado.
     *
     * @param returned lo que se devuelve a la empresa: la fianza entera si no hay nada que descontar
     */
    RentalDto resolveDeposit(long rentalId, BigDecimal returned) throws ApplicationException;

    /**
     * El club cancela los alquileres activos de los días que coinciden en algún momento con {@code [from, to)}, por la
     * orden de reparación de la incidencia. A cada empresa se le devuelve todo lo que pagó, sin compensación; queda
     * registrado en el alquiler, en su pago ({@code payment.refunded_at}) y en la auditoría.
     *
     * @return alquileres cancelados
     */
    int cancelForRepair(long facilityId, long ticketId, LocalDateTime from, LocalDateTime to);

    /**
     * Alquileres que cancelaría una orden de reparación en {@code [from, to)}.
     */
    int countForRepair(long facilityId, LocalDateTime from, LocalDateTime to);
}
