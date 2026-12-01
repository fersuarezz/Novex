package giis.ips.service.auditor;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/**
 * Contraseñas aleatorias para las cuentas de auditor. Se escriben en un correo, así que no usan caracteres que se
 * confunden entre sí (0 y O, 1, l e I).
 */
@Component
public class AuditorPasswordGenerator {

    static final int LENGTH = 14;
    static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";

    private final SecureRandom random = new SecureRandom();

    public String generate() {
        StringBuilder password = new StringBuilder(LENGTH);
        for (int i = 0; i < LENGTH; i++)
            password.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        return password.toString();
    }
}
