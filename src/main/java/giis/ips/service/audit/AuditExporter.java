package giis.ips.service.audit;

import giis.ips.domain.model.audit.AuditEntryDto;
import giis.ips.domain.model.audit.ExportFormat;
import giis.ips.domain.model.audit.summary.AuditSummaryDto;
import jakarta.annotation.Nullable;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Convierte lo exportado (ya sin datos personales) en un fichero:
 * <ul>
 *     <li>Excel ({@link AuditWorkbook}): una portada y una hoja por cada parte marcada.</li>
 *     <li>PDF ({@link AuditSummaryPdf}): los resúmenes como informe.</li>
 *     <li>CSV: el registro en una sola tabla.</li>
 * </ul>
 * Las columnas del registro son las mismas en el CSV y en el Excel: nº, fecha y hora, usuario, roles, módulo, acción,
 * entidad, id de la entidad y detalles.
 */
@Component
@RequiredArgsConstructor
public class AuditExporter {

    static final char SEPARATOR = ';';
    private static final String BOM = "﻿";
    private static final DateTimeFormatter CSV_DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final MessageSource messageSource;

    /**
     * @param entries las entradas del registro, si se exporta
     * @param summary los resúmenes del periodo, si se exporta alguno
     */
    public byte[] export(ExportInfo info, List<AuditEntryDto> entries, @Nullable AuditSummaryDto summary,
                         ExportFormat format, Locale locale) {
        AuditTexts texts = new AuditTexts(messageSource, locale);
        return switch (format) {
            case CSV -> csv(entries, texts);
            case XLSX -> new AuditWorkbook(texts, info, entries, summary).write();
            case PDF -> new AuditSummaryPdf(texts, info, summary).render();
        };
    }

    private static byte[] csv(List<AuditEntryDto> entries, AuditTexts texts) {
        StringBuilder out = new StringBuilder(BOM);
        appendCsvRow(out, texts.logHeaders());
        for (AuditEntryDto entry : entries) {
            appendCsvRow(out, List.of(
                    String.valueOf(entry.id()),
                    CSV_DATE_TIME.format(entry.occurredAt()),
                    texts.actor(entry),
                    texts.roles(entry),
                    texts.message("audit.module." + entry.module()),
                    texts.message("audit.action." + entry.action()),
                    texts.message("audit.entity." + entry.entityType()),
                    entry.entityId() == null ? "" : String.valueOf(entry.entityId()),
                    texts.details(entry)));
        }
        return out.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static void appendCsvRow(StringBuilder out, List<String> values) {
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                out.append(SEPARATOR);
            }
            out.append(csvField(values.get(i)));
        }
        out.append("\r\n");
    }

    /**
     * Entre comillas si lleva separador, comillas o saltos de línea. Lo que empieza como una fórmula (=, +, -, @) lleva
     * delante un apóstrofo para que la hoja de cálculo no la ejecute: los comentarios son texto libre.
     */
    static String csvField(String value) {
        String safe = value;
        if (!safe.isEmpty() && "=+-@\t\r".indexOf(safe.charAt(0)) >= 0) {
            safe = "'" + safe;
        }
        if (safe.indexOf(SEPARATOR) >= 0 || safe.indexOf('"') >= 0 || safe.indexOf('\n') >= 0 || safe.indexOf('\r') >= 0) {
            return '"' + safe.replace("\"", "\"\"") + '"';
        }
        return safe;
    }
}
