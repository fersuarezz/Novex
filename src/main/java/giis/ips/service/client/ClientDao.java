package giis.ips.service.client;

import giis.ips.domain.model.booking.PartnerDto;
import giis.ips.domain.model.client.ClientCredentials;
import giis.ips.domain.model.client.ClientProfileDto;
import giis.ips.domain.model.client.MemberRegistration;
import giis.ips.domain.model.user.UserDto;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;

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

    /**
     * Todos los clientes, activos o no, ordenados por nombre y apellidos.
     */
    List<UserDto> findAll();

    /**
     * IBAN de cada cliente, por su identificador. Los que no existen o se han dado de baja (sin IBAN) no aparecen.
     */
    Map<Long, String> getIbans(Collection<Long> clientIds);

    /**
     * Si el usuario es socio: tiene fila de cliente y no se ha dado de baja.
     */
    boolean isMember(long userId);

    /**
     * Si el usuario tiene fila de cliente, aunque se haya dado de baja.
     */
    boolean hasRow(long userId);

    /**
     * Los datos personales del socio, o vacío si no es socio.
     */
    Optional<ClientProfileDto> findProfile(long clientId);

    /**
     * Con qué se comprueba la contraseña del socio activo con ese correo; vacío si no existe, se dio de baja o no se
     * registró con contraseña.
     */
    Optional<ClientCredentials> findCredentialsByEmail(String email);

    /**
     * Convierte en socio a un usuario que todavía no tiene fila de cliente.
     */
    void insert(long userId, MemberRegistration registration);

    /**
     * Vuelve a hacer socio a quien se dio de baja y sigue teniendo fila de cliente.
     */
    void reactivate(long userId, MemberRegistration registration);

    void updateDetails(long clientId, LocalDate birthDate, String iban, boolean acceptsCommunications);

    /**
     * Da de baja al socio: vacía sus datos personales, su contraseña y su consentimiento, lo saca de su familia y lo marca como baja. La
     * fila se conserva porque sus recibos, facturas y bonos la referencian.
     */
    void markDeleted(long clientId);
}
