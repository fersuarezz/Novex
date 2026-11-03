package giis.ips.service.client;

import giis.ips.domain.model.booking.PartnerDto;
import giis.ips.domain.model.client.ClientDto;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ClientDao {

    boolean existsActive(long clientId);

    /**
     * Los socios activos con esos DNI. Los que no existen o están inactivos no aparecen.
     */
    List<PartnerDto> findActiveByNifs(Collection<String> nifs);

    Optional<ClientDto> getById(long clientId);

    boolean hasFamily(long clientId);
}
