package giis.ips.service.invoice;

import giis.ips.domain.model.invoice.Intake;
import giis.ips.domain.model.invoice.IntakeFile;
import giis.ips.domain.model.invoice.PayerDto;
import giis.ips.domain.model.invoice.Receipt;
import giis.ips.domain.model.invoice.ReceiptBatch;
import giis.ips.domain.model.invoice.ReceiptStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface ReceiptDao {

    long insert(long clientId);

    /**
     * Crea, {@code GENERATED} y sin lote, el recibo que reemite el devuelto, con su número de reclamación y el
     * recargo indicado.
     */
    long insertReissue(long clientId, long reissueOfId, int claim, BigDecimal surcharge);
    List<Receipt> findByIds(Collection<Long> ids);
    List<Long> findIdsByStatus(ReceiptStatus status);
    List<Long> findIdsByBatch(long batchId);

    long insertBatch(String bankCode);
    Optional<ReceiptBatch> findBatch(long batchId);
    List<ReceiptBatch> findBatches();

    /**
     * Asigna el lote a los recibos {@code GENERATED} sin lote y los deja {@code ISSUED}.
     *
     * @return cuántos recibos se han asignado
     */
    int assignBatch(Collection<Long> receiptIds, long batchId);

    /**
     * Guarda la respuesta del banco al lote, con el fichero recibido. Solo puede haber una por lote.
     */
    long insertIntake(long batchId, String bank, LocalDate date, IntakeFile file);
    Optional<Intake> findIntakeByBatch(long batchId);
    Optional<IntakeFile> findIntakeFile(long batchId);

    /**
     * Deja {@code RETURNED}, con su motivo, el recibo si está {@code ISSUED} en ese lote.
     *
     * @return si se ha devuelto
     */
    boolean returnReceipt(long receiptId, long batchId, String reason);

    /**
     * Deja {@code COLLECTED} los recibos del lote que siguen {@code ISSUED}.
     *
     * @return cuántos recibos se han cobrado
     */
    int collectIssued(long batchId);

    /**
     * Deja {@code RECLAIMED}, con su motivo, el recibo si está {@code RETURNED}. No crea su reemisión.
     *
     * @return si se ha reclamado
     */
    boolean reclaim(long receiptId);

    /**
     * Recibos {@code RECLAIMED} cuya reemisión todavía no se ha generado, por orden.
     */
    List<Receipt> findReclaimedWithoutReissue();

    /**
     * Si ya se ha generado la reemisión del recibo.
     */
    boolean existsReissueOf(long receiptId);

    /**
     * Guarda en los recibos del cliente creados desde {@code issuedAfter} el nombre y NIF del pagador, para que sigan
     * identificados cuando se borren sus datos personales. Los más antiguos ya no hay obligación de conservarlos.
     */
    void keepPayer(long clientId, PayerDto payer, LocalDateTime issuedAfter);

    /**
     * Borra el nombre y NIF del pagador de los recibos creados hasta {@code issuedUntil}, cuyo plazo de conservación
     * ya ha terminado.
     *
     * @return cuántos recibos se han borrado
     */
    int purgePayers(LocalDateTime issuedUntil);

    /**
     * El pagador conservado de cada cliente, por identificador. Los que no se han dado de baja no aparecen.
     */
    Map<Long, PayerDto> findPayers(Collection<Long> clientIds);
}
