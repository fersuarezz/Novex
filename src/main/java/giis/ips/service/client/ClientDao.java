package giis.ips.service.client;

import giis.ips.domain.model.booking.PartnerDto;

import java.util.Collection;
import java.util.List;

public interface ClientDao {

    boolean existsActive(long clientId);

    /**
     * Los socios activos con esos DNI. Los que no existen o están inactivos no aparecen.
     */
    List<PartnerDto> findActiveByNifs(Collection<String> nifs);
}
