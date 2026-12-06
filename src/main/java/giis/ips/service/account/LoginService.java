package giis.ips.service.account;

import giis.ips.domain.exception.ApplicationException;

public interface LoginService {

    /**
     * Comprueba el correo y la contraseña. Cada usuario tiene una sola contraseña, con la que entra con todos los
     * roles que tiene.
     *
     * @return el id del usuario
     * @throws ApplicationException si no coinciden, o si la contraseña es de un auditor cuya cuenta ha caducado y no
     *                              tiene ningún otro rol con el que entrar
     */
    long authenticate(String email, String password) throws ApplicationException;
}
