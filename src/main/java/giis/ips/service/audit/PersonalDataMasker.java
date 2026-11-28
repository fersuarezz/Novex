package giis.ips.service.audit;

import jakarta.annotation.Nullable;

import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Oculta los datos personales de lo que ve y exporta el auditor externo: DNI, NIE, IBAN, correos y teléfonos, estén
 * en un dato con nombre propio o dentro de un texto libre (un comentario). El registro los guarda completos.
 * <ul>
 *     <li>DNI y NIE, como recomienda la AEPD: {@code 12345678Z -> ***4567**}, {@code X1234567L -> ****4567*}.</li>
 *     <li>IBAN: solo el país y los cuatro últimos dígitos, {@code ES** **** ... 1336}.</li>
 *     <li>Correo: la primera letra y el dominio, {@code l***@example.com}.</li>
 *     <li>Teléfono: los tres últimos dígitos.</li>
 * </ul>
 * Los nombres se cambian por seudónimos en {@link AuditEntryProtector}.
 */
public final class PersonalDataMasker {

    /** Datos que son personales aunque no tengan el formato esperado (p. ej. un NIF mal escrito). */
    static final Set<String> SENSITIVE_KEYS = Set.of("nif", "nifs", "partnerNifs", "email", "iban");

    private static final Pattern IBAN = Pattern.compile("\\b([A-Z]{2})(\\d{2}(?: ?[A-Z0-9]{4}){3,7}(?: ?[A-Z0-9]{1,4})?)\\b");
    private static final Pattern EMAIL = Pattern.compile("\\b([A-Za-z0-9])[A-Za-z0-9._%+-]*@([A-Za-z0-9.-]+\\.[A-Za-z]{2,})\\b");
    private static final Pattern DNI = Pattern.compile("\\b\\d{3}(\\d{4})\\d[A-Za-z]\\b");
    private static final Pattern NIE = Pattern.compile("\\b[XYZxyz]\\d{3}(\\d{4})[A-Za-z]\\b");
    private static final Pattern PHONE = Pattern.compile("(?<![\\d.,])(?:\\+34 ?)?[6789]\\d{2} ?\\d{3} ?(\\d{3})(?![\\d.,])");

    private PersonalDataMasker() {
    }

    /** Oculta los datos personales de un dato: entero si la clave es de un dato personal, y lo que lo parezca si no. */
    @Nullable
    public static String mask(String key, @Nullable String value) {
        if (value == null || value.isEmpty()) {
            return value;
        }
        String masked = maskText(value);
        if (SENSITIVE_KEYS.contains(key) && masked.equals(value)) {
            return hideAllButLast(value, 2);
        }
        return masked;
    }

    /** Oculta lo que parezca un dato personal dentro de un texto. */
    @Nullable
    public static String maskText(@Nullable String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        String masked = replace(IBAN, text, m -> m.group(1) + hideDigits(m.group(2)));
        masked = replace(EMAIL, masked, m -> m.group(1) + "***@" + m.group(2));
        masked = replace(NIE, masked, m -> "****" + m.group(1) + "*");
        masked = replace(DNI, masked, m -> "***" + m.group(1) + "**");
        return replace(PHONE, masked, m -> "******" + m.group(1));
    }

    /** Cambia por asteriscos los dígitos menos los cuatro últimos, manteniendo los espacios. */
    private static String hideDigits(String iban) {
        StringBuilder out = new StringBuilder(iban);
        int keep = 4;
        for (int i = out.length() - 1; i >= 0; i--) {
            if (out.charAt(i) == ' ') {
                continue;
            }
            if (keep > 0) {
                keep--;
            } else {
                out.setCharAt(i, '*');
            }
        }
        return out.toString();
    }

    private static String hideAllButLast(String value, int visible) {
        if (value.length() <= visible) {
            return "*".repeat(value.length());
        }
        return "*".repeat(value.length() - visible) + value.substring(value.length() - visible);
    }

    private static String replace(Pattern pattern, String text, java.util.function.Function<Matcher, String> replacement) {
        Matcher matcher = pattern.matcher(text);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            matcher.appendReplacement(out, Matcher.quoteReplacement(replacement.apply(matcher)));
        }
        matcher.appendTail(out);
        return out.toString();
    }
}
