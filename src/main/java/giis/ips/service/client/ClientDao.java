package giis.ips.service.client;

import giis.ips.domain.model.user.UserDto;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface ClientDao {

    boolean existsActive(long clientId);

    /**
     * Todos los clientes, activos o no, ordenados por nombre y apellidos.
     */
    List<UserDto> findAll();

    /**
     * IBAN de cada cliente, por su identificador. Los que no existen no aparecen.
     */
    Map<Long, String> getIbans(Collection<Long> clientIds);
}
