package giis.ips.service.invoice;

import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.invoice.BankResponse;
import giis.ips.domain.model.invoice.ReturnedReceipt;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/**
 * Lee el fichero de respuesta del banco con el formato que corresponde a su extensión y comprueba que cada
 * recibo devuelto aparece una sola vez y con su motivo.
 */
@Component
public class BankResponseReader {

    static final int MAX_REASON_LENGTH = 255;

    private final List<BankResponseParser> parsers;

    public BankResponseReader(List<BankResponseParser> parsers) {
        this.parsers = parsers;
    }

    public BankResponse read(String fileName, byte[] content) throws ValidationException {
        if (content == null || content.length == 0)
            throw new ValidationException("receipt.response.empty");
        String extension = extension(fileName);
        BankResponseParser parser = parsers.stream()
                .filter(candidate -> candidate.extensions().contains(extension))
                .findFirst()
                .orElseThrow(() -> new ValidationException("receipt.response.unsupportedFormat",
                        String.join(", ", supportedExtensions())));

        BankResponse response = parser.parse(content);
        Set<Long> ids = new HashSet<>();
        for (ReturnedReceipt returned : response.returned()) {
            if (!ids.add(returned.receiptId()))
                throw new ValidationException("receipt.response.duplicated", returned.receiptId());
            if (returned.reason() == null || returned.reason().isBlank())
                throw new ValidationException("receipt.response.reasonRequired", returned.receiptId());
            if (returned.reason().length() > MAX_REASON_LENGTH)
                throw new ValidationException("receipt.response.reasonTooLong", returned.receiptId(),
                        MAX_REASON_LENGTH);
        }
        return response;
    }

    /**
     * Extensiones que se pueden cargar, en orden alfabético.
     */
    public Set<String> supportedExtensions() {
        Set<String> extensions = new TreeSet<>();
        parsers.forEach(parser -> extensions.addAll(parser.extensions()));
        return extensions;
    }

    private static String extension(String fileName) {
        if (fileName == null)
            return "";
        int dot = fileName.lastIndexOf('.');
        return dot < 0 ? "" : fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
