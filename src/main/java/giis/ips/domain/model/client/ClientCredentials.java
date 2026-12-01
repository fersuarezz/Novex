package giis.ips.domain.model.client;

/**
 * Con qué se comprueba la contraseña de un socio al iniciar sesión.
 */
public record ClientCredentials(long clientId, String passwordHash) {
}
