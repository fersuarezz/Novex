package giis.ips.controller;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAccessor;
import java.util.Arrays;
import java.util.Locale;

public final class DateFormats {

    private DateFormats() {
    }

    public static String date(TemporalAccessor value, Locale locale) {
        return DateTimeFormatter.ofPattern("d MMM yyyy", locale).format(value);
    }

    public static Object[] localize(Object[] args, Locale locale) {
        if (args == null) {
            return null;
        }
        return Arrays.stream(args)
                .map(arg -> arg instanceof LocalDate d ? date(d, locale) : arg)
                .toArray();
    }
}
