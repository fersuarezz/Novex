package giis.ips.service.audit;

import giis.ips.domain.model.audit.AuditEntryDto;
import giis.ips.domain.model.audit.ExportSection;
import giis.ips.domain.model.dashboard.DateRange;
import jakarta.annotation.Nullable;
import org.springframework.context.MessageSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/** Los textos de una exportación en un idioma: los mismos en el CSV, el Excel y el PDF. */
final class AuditTexts {

    static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    /** Columnas del registro, en el CSV y en el Excel. */
    static final List<String> LOG_COLUMNS = List.of("id", "occurredAt", "actor", "roles", "module", "action",
            "entity", "entityId", "details");
    static final String NONE = "—";

    private final MessageSource messageSource;
    private final Locale locale;

    AuditTexts(MessageSource messageSource, Locale locale) {
        this.messageSource = messageSource;
        this.locale = locale;
    }

    Locale locale() {
        return locale;
    }

    String message(String code, Object... args) {
        return messageSource.getMessage(code, args, code, locale);
    }

    /** El texto de la clave o, si no lo hay, el que se da. */
    String messageOr(String code, String fallback) {
        return messageSource.getMessage(code, null, fallback, locale);
    }

    String section(ExportSection section) {
        return message("audit.export.section." + section);
    }

    List<String> logHeaders() {
        return LOG_COLUMNS.stream().map(column -> message("audit.column." + column)).toList();
    }

    String actor(AuditEntryDto entry) {
        return entry.bySystem() ? message("audit.actor.system") : entry.actorName();
    }

    String roles(AuditEntryDto entry) {
        return entry.actorRoles().stream()
                .map(role -> message("audit.actorRole." + role))
                .collect(Collectors.joining(", "));
    }

    /** Un "Etiqueta: valor" por cada dato, con la etiqueta traducida si la hay. */
    List<String> detailLines(AuditEntryDto entry) {
        List<String> lines = new ArrayList<>();
        entry.details().forEach((key, value) -> lines.add(messageOr("audit.detail." + key, key) + ": " + value));
        return lines;
    }

    /** "Etiqueta: valor; Etiqueta: valor". */
    String details(AuditEntryDto entry) {
        return String.join("; ", detailLines(entry));
    }

    String date(LocalDate date) {
        return DATE.format(date);
    }

    String dateTime(LocalDateTime dateTime) {
        return DATE_TIME.format(dateTime);
    }

    /** "Del 01/11/2026 al 25/11/2026". */
    String period(DateRange range) {
        return message("audit.export.period", date(range.from()), date(range.to()));
    }

    /** "noviembre 2026" con mayúscula: "Noviembre 2026". */
    String month(LocalDate firstDay) {
        String month = DateTimeFormatter.ofPattern("LLLL yyyy", locale).format(firstDay);
        return month.substring(0, 1).toUpperCase(locale) + month.substring(1);
    }

    String money(BigDecimal amount) {
        return String.format(locale, "%,.2f €", amount);
    }

    String integer(long value) {
        return String.format(locale, "%,d", value);
    }

    String hours(@Nullable BigDecimal hours) {
        return hours == null ? NONE : String.format(locale, "%,.1f h", hours);
    }

    String percent(@Nullable BigDecimal percent) {
        return percent == null ? NONE : String.format(locale, "%,.1f %%", percent);
    }

    String facilityType(String type) {
        return messageOr("facility." + type, type);
    }
}
