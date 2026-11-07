package giis.ips.domain.model.invoice;

import java.util.Locale;

/**
 * Entidad bancaria de una cuenta: los dígitos 5 a 8 del IBAN ({@code ES91 2100 ...} es la entidad 2100).
 */
public final class BankCode {

    private static final int START = 4;
    private static final int END = 8;

    private BankCode() {}

    public static String of(String iban) {
        String compact = iban.replaceAll("\s", "").toUpperCase(Locale.ROOT);
        if (compact.length() < END) {
            throw new IllegalArgumentException("IBAN too short: " + iban);
        }
        return compact.substring(START, END);
    }
}
