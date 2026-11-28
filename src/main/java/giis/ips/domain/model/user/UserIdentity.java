package giis.ips.domain.model.user;

/**
 * Quién es el usuario que ya tiene un DNI, para saber si quien se registra con él es la misma persona.
 */
public record UserIdentity(long id, String email, boolean active) {
}
