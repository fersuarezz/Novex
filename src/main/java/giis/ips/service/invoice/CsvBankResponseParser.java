package giis.ips.service.invoice;

import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.invoice.BankResponse;
import giis.ips.domain.model.invoice.ReturnedReceipt;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Respuesta del banco en CSV, separado por comas o por punto y coma, con cabecera y una fila por recibo
 * devuelto. Si no se ha devuelto ninguno, una fila con el lote y el recibo vacío:
 * <pre>
 * batchId;receiptId;reason
 * 3;7;Sin fondos
 * 3;9;"Cuenta cancelada; avisar al cliente"
 * </pre>
 */
@Component
public class CsvBankResponseParser implements BankResponseParser {

    private static final List<String> HEADER = List.of("batchId", "receiptId", "reason");

    @Override
    public Set<String> extensions() {
        return Set.of("csv");
    }

    @Override
    public BankResponse parse(byte[] content) throws ValidationException {
        // Excel guarda el CSV en UTF-8 con BOM
        List<String> lines = new String(content, StandardCharsets.UTF_8).replace("﻿", "").lines()
                .filter(line -> !line.isBlank())
                .toList();
        if (lines.isEmpty())
            throw new ValidationException("receipt.response.empty");
        char separator = lines.get(0).indexOf(';') >= 0 ? ';' : ',';
        List<String> header = split(lines.get(0), separator, 1).stream()
                .map(column -> column.strip().toLowerCase(Locale.ROOT))
                .toList();
        if (!header.equals(HEADER.stream().map(column -> column.toLowerCase(Locale.ROOT)).toList()))
            throw new ValidationException("receipt.response.malformed", String.join(";", HEADER));

        Long batchId = null;
        List<ReturnedReceipt> returned = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {
            List<String> row = split(lines.get(i), separator, i + 1);
            if (row.size() != HEADER.size())
                throw new ValidationException("receipt.response.badRow", i + 1, HEADER.size());
            long rowBatch = BankResponseFields.id(row.get(0), "batchId");
            if (batchId != null && batchId != rowBatch)
                throw new ValidationException("receipt.response.severalBatches");
            batchId = rowBatch;
            if (!row.get(1).isBlank())
                returned.add(new ReturnedReceipt(BankResponseFields.id(row.get(1), "receiptId"), row.get(2).strip()));
        }
        if (batchId == null)
            throw new ValidationException("receipt.response.missingField", "batchId");
        return new BankResponse(batchId, returned);
    }

    /**
     * Separa una línea en columnas; un valor entre comillas puede contener el separador, y "" es una comilla.
     */
    private static List<String> split(String line, char separator, int lineNumber) throws ValidationException {
        List<String> columns = new ArrayList<>();
        StringBuilder column = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quoted) {
                if (c == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    column.append('"');
                    i++;
                } else if (c == '"') {
                    quoted = false;
                } else {
                    column.append(c);
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == separator) {
                columns.add(column.toString());
                column.setLength(0);
            } else {
                column.append(c);
            }
        }
        if (quoted)
            throw new ValidationException("receipt.response.badRow", lineNumber, HEADER.size());
        columns.add(column.toString());
        return columns;
    }
}
