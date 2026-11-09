package giis.ips.service.invoice;

import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.invoice.BankResponse;

import java.util.Set;

/**
 * Lee un formato de fichero de respuesta del banco. Para admitir otro formato basta con añadir un
 * {@code @Component} que implemente esta interfaz.
 */
public interface BankResponseParser {

    /**
     * Extensiones de fichero que lee, en minúsculas y sin el punto.
     */
    Set<String> extensions();

    /**
     * @throws ValidationException si el contenido no sigue el formato
     */
    BankResponse parse(byte[] content) throws ValidationException;
}
