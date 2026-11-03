package giis.ips.domain.model.booking;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Reserva que pide un socio. En las instalaciones de uso colectivo indica también al resto del grupo por su DNI.
 *
 * @param partnerNifs DNI de los socios que reservan con él, sin incluirle; vacío en las de uso individual
 */
public record NewBookingDto(long facilityId, LocalDateTime start, List<String> partnerNifs) {

    public NewBookingDto {
        partnerNifs = partnerNifs == null ? List.of() : partnerNifs.stream()
                .map(PartnerDto::normalizeNif)
                .filter(nif -> !nif.isEmpty())
                .distinct()
                .toList();
    }
}
