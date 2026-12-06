package giis.ips.domain.model.user;

/**
 * La contraseña (ya hasheada) con la que entra un usuario. Es una sola, para todos sus roles.
 */
public record UserCredentials(long userId, String passwordHash) {
}
