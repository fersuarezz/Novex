package giis.ips.security;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/**
 * Contraseñas aleatorias para las cuentas que emite un administrador (auditores, restablecer la de un empleado). Se
 * comunican por escrito, así que no usan caracteres que se confunden entre sí (0 y O, 1, l e I).
 */
@Component
public class PasswordGenerator {

    public static final int LENGTH = 14;
    public static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";

    private final SecureRandom random = new SecureRandom();

    public String generate() {
        StringBuilder password = new StringBuilder(LENGTH);
        for (int i = 0; i < LENGTH; i++)
            password.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        return password.toString();
    }
}
