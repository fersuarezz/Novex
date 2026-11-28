package giis.ips.service.audit;

import giis.ips.domain.model.user.UserDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Collection;
import java.util.HexFormat;
import java.util.Locale;

/**
 * Seudónimos de las personas para el auditor externo, p. ej. {@code U-7F3A2C9B}: la misma persona tiene siempre el
 * mismo, así que se puede seguir lo que hizo sin saber quién es.
 * <p>
 * Es seudonimización y no anonimización: el seudónimo es un HMAC-SHA256 del id del usuario con una clave secreta
 * ({@code audit.pseudonym.key}) que solo tiene el club. Con la clave, el club puede volver a saber de quién es cada
 * seudónimo (calculándolo para cada usuario); sin ella, no se puede ni deducir del id ni adivinar.
 */
@Component
public class Pseudonymizer {

    static final String PREFIX = "U-";
    /** 4 bytes: 8 cifras hexadecimales. Con miles de usuarios la probabilidad de que dos coincidan es despreciable. */
    private static final int BYTES = 4;
    private static final String ALGORITHM = "HmacSHA256";

    private final SecretKeySpec key;

    public Pseudonymizer(@Value("${audit.pseudonym.key}") String key) {
        if (key == null || key.isBlank()) {
            throw new IllegalStateException("Falta la clave de los seudónimos (audit.pseudonym.key)");
        }
        this.key = new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), ALGORITHM);
    }

    /** El seudónimo de un usuario. */
    public String of(long userId) {
        return hash("user:" + userId);
    }

    /**
     * El seudónimo de un nombre que no es de ningún usuario conocido (o que comparten varios): estable, pero sin
     * relación con el de ningún usuario.
     */
    String ofUnknownName(String name) {
        return hash("name:" + PeopleDirectory.normalize(name));
    }

    /** Para traducir nombres a seudónimos en una consulta: se crea con las personas que hay en ese momento. */
    public PeopleDirectory directory(Collection<UserDto> people) {
        return new PeopleDirectory(this, people);
    }

    private String hash(String value) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(key);
            byte[] digest = mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
            return PREFIX + HexFormat.of().formatHex(digest, 0, BYTES).toUpperCase(Locale.ROOT);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("No se pudo calcular el seudónimo", e);
        }
    }
}
