package giis.ips.service.client;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.client.ClientProfileDto;
import giis.ips.domain.model.client.NewClientDto;
import giis.ips.domain.model.client.UpdateClientDto;
import giis.ips.domain.model.user.UserDto;

/**
 * La cuenta del socio: alta, inicio de sesión, "Mi perfil" y baja. Solo los socios se registran; los empleados los da de
 * alta el administrador y los administradores vienen cargados en el sistema.
 */
public interface ClientService {

    /**
     * Registra un socio nuevo, que debe aceptar los términos y condiciones, con una contraseña de al menos 8
     * caracteres. Si el DNI y el correo son los de un empleado o administrador, este pasa a ser también socio
     * (con la contraseña elegida solo para entrar como socio) y se conservan sus datos de usuario; si es el de
     * quien ya es socio, no se registra. También vuelve a hacer socio a quien se dio de baja.
     *
     * @return el usuario registrado
     * @throws ApplicationException si falta o no es válido algún dato, no acepta los términos, las contraseñas no
     *                              coinciden o el DNI o el correo ya son de otro usuario
     */
    UserDto register(NewClientDto client) throws ApplicationException;

    /**
     * Comprueba el correo y la contraseña de un socio.
     *
     * @throws ApplicationException si no coinciden con los de ningún socio activo
     */
    UserDto authenticate(String email, String password) throws ApplicationException;

    /**
     * Los datos personales del socio (derecho de acceso).
     */
    ClientProfileDto getProfile(long clientId) throws NotFoundException;

    /**
     * Rectifica los datos personales del socio (derecho de rectificación).
     */
    void updateProfile(long clientId, UpdateClientDto client) throws ApplicationException;

    /**
     * Da de baja al socio (derecho de supresión): se borran sus datos personales y su contraseña y se le da de baja de
     * sus cursos; sus recibos, facturas y bonos se conservan, sin datos que lo identifiquen. Si también es empleado
     * o administrador, sigue siéndolo con sus datos de usuario.
     *
     * @throws ApplicationException si tiene recibos sin cobrar (o por generar) o reservas por venir
     */
    void deleteAccount(long clientId) throws ApplicationException;

    /**
     * Borra el nombre y NIF que conservan los recibos de socios dados de baja cuando ya ha pasado el plazo que el club
     * debe guardar las facturas ({@code retention.invoices-years}, 6 años por defecto: el Código de Comercio).
     *
     * @return cuántos recibos han quedado sin datos del pagador
     */
    int purgeExpiredPayerData();
}
