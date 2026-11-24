package giis.ips.service.rental;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.rental.NewRentalDto;
import giis.ips.domain.model.rental.RentalDto;
import giis.ips.domain.model.rental.RentalQuoteDto;

import java.math.BigDecimal;
import java.time.LocalDate;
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
     * Primer día que se puede alquilar: mañana.
     */
    LocalDate firstRentableDate();

    /**
     * Comprueba que la instalación se pueda alquilar ese día y calcula lo que costaría.
     */
    RentalQuoteDto quote(long facilityId, LocalDate date) throws ApplicationException;

    /**
     * Alquila la instalación: cancela las reservas de socios de ese día, sin devolverles el uso del bono, y registra
     * el pago del alquiler, la indemnización y la fianza.
     *
     * @return lo que se ha cobrado, con las reservas canceladas en {@link RentalQuoteDto#affectedBookings()}
     */
    RentalQuoteDto rent(NewRentalDto rental) throws ApplicationException;

    List<RentalDto> listRentals();

    /**
     * Revisa la fianza de un alquiler cuyo día ya ha pasado.
     *
     * @param deduction lo que se descuenta: 0 si se da el visto bueno y se devuelve entera
     */
    RentalDto resolveDeposit(long rentalId, BigDecimal deduction) throws ApplicationException;

    /**
     * Cancela los alquileres activos de la instalación de hoy en adelante porque se ha abierto una orden de
     * mantenimiento. No se devuelve nada ni se avisa a nadie.
     *
     * @return alquileres cancelados
     */
    int cancelForMaintenance(long facilityId, long ticketId);
}
