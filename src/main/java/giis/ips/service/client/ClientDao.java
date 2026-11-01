package giis.ips.service.client;

import giis.ips.domain.model.client.ClientDto;

import java.util.Optional;

public interface ClientDao {

    boolean existsActive(long clientId);

    Optional<ClientDto> getById(long clientId);

    boolean hasFamily(long clientId);
}
