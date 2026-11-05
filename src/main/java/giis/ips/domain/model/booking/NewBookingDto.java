package giis.ips.domain.model.booking;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Reserva que pide un socio. En las instalaciones de uso colectivo indica también al resto del grupo por su DNI.
 *
 * @param partnerNifs DNI de los socios que reservan con él, sin incluirle; vacío en las de uso individual
 * @param hours       horas que dura la reserva (1 o 2)
 */
public record NewBookingDto(long facilityId, LocalDateTime start, List<String> partnerNifs, int hours) {

    public NewBookingDto {
        partnerNifs = partnerNifs == null ? List.of() : partnerNifs.stream()
                .map(PartnerDto::normalizeNif)
                .filter(nif -> !nif.isEmpty())
                .distinct()
                .toList();
    }

    /**
     * Reserva de una hora.
     */
    public NewBookingDto(long facilityId, LocalDateTime start, List<String> partnerNifs) {
        this(facilityId, start, partnerNifs, BookingSlot.MIN_HOURS);
    }
}
