package giis.ips.service.invoice;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.invoice.BankResponseResult;
import giis.ips.domain.model.invoice.IntakeFile;
import giis.ips.domain.model.invoice.ReceiptBatchDto;
import giis.ips.domain.model.invoice.ReceiptBatchExport;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

public interface ReceiptBatchService {

    /**
     * Lotes con sus recibos, del más reciente al más antiguo.
     */
    List<ReceiptBatchDto> listBatches();

    /**
     * Entidad bancaria de cada cliente, por su identificador.
     */
    Map<Long, String> bankCodes(Collection<Long> clientIds);

    /**
     * Crea un lote con los recibos y lo exporta: genera la orden de domiciliación SEPA de cada recibo, que pasa a
     * {@code ISSUED}. Todos deben estar {@code GENERATED}, sin lote, y ser de clientes de la misma entidad bancaria.
     */
    ReceiptBatchExport createBatch(List<Long> receiptIds) throws ApplicationException;

    /**
     * Registra el fichero con el que el banco responde a un lote: los recibos que aparecen en él pasan a
     * {@code RETURNED} con su motivo, y el resto de recibos del lote a {@code COLLECTED}. Se guarda el fichero
     * con la fecha de hoy. El formato se elige por la extensión del fichero.
     */
    BankResponseResult registerResponse(String fileName, byte[] content) throws ApplicationException;

    /**
     * Fichero con el que el banco respondió al lote.
     */
    IntakeFile getResponseFile(long batchId) throws NotFoundException;

    /**
     * Extensiones de los ficheros de respuesta que se pueden cargar.
     */
    Set<String> responseFormats();
}
