package giis.ips.controller.audit;

import giis.ips.domain.model.audit.ActorRole;
import giis.ips.domain.model.audit.AuditAction;
import giis.ips.domain.model.audit.AuditEntity;
import giis.ips.domain.model.audit.AuditModule;
import giis.ips.domain.model.audit.ExportFormat;
import giis.ips.domain.model.audit.ExportSection;
import giis.ips.domain.model.invoice.ReceiptStatus;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.context.NoSuchMessageException;
import org.springframework.context.support.ResourceBundleMessageSource;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Las vistas del auditor y la exportación sacan el texto de cada valor de los enumerados; si falta uno, la página falla.
 */
class AuditMessagesTest {

    private static List<String> codes() {
        List<String> codes = new ArrayList<>();
        Arrays.stream(AuditModule.values()).forEach(v -> codes.add("audit.module." + v));
        Arrays.stream(AuditAction.values()).forEach(v -> codes.add("audit.action." + v));
        Arrays.stream(AuditEntity.values()).forEach(v -> codes.add("audit.entity." + v));
        Arrays.stream(ActorRole.values()).forEach(v -> codes.add("audit.actorRole." + v));
        Arrays.stream(ExportSection.values()).forEach(v -> {
            codes.add("audit.export.section." + v);
            codes.add("audit.export.section." + v + ".hint");
        });
        Arrays.stream(ExportFormat.values()).forEach(v -> {
            codes.add("audit.export.format." + v);
            codes.add("audit.export.format." + v + ".hint");
        });
        Arrays.stream(ReceiptStatus.values())
                .filter(status -> status != ReceiptStatus.NOT_GENERATED)
                .forEach(v -> codes.add("audit.summary.economic.receiptStatus." + v));
        return codes;
    }

    @ParameterizedTest
    @ValueSource(strings = {"es", "en"})
    void cadaValorTieneSuTexto(String language) {
        ResourceBundleMessageSource messages = new ResourceBundleMessageSource();
        messages.setBasename("messages");
        messages.setDefaultEncoding(StandardCharsets.UTF_8.name());
        messages.setFallbackToSystemLocale(false);
        messages.setUseCodeAsDefaultMessage(false);

        List<String> missing = codes().stream()
                .filter(code -> {
                    try {
                        messages.getMessage(code, null, Locale.forLanguageTag(language));
                        return false;
                    } catch (NoSuchMessageException e) {
                        return true;
                    }
                })
                .toList();

        assertEquals(List.of(), missing);
    }
}
