package giis.ips.service.rental;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.rental.CompanyDto;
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
     * de ese día devolviéndoles el uso del bono, y registra el pago del alquiler, de esas reservas a precio de uso
     * individual y de la fianza.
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
     * Cancela los alquileres activos de la instalación de hoy en adelante porque se ha abierto una orden de
     * mantenimiento. No se devuelve nada ni se avisa a nadie.
     *
     * @return alquileres cancelados
     */
    int cancelForMaintenance(long facilityId, long ticketId);
}
