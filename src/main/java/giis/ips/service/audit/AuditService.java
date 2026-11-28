package giis.ips.service.audit;

import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.audit.AuditEntryDto;
import giis.ips.domain.model.audit.AuditExport;
import giis.ips.domain.model.audit.AuditFilter;
import giis.ips.domain.model.audit.ExportRequest;
import giis.ips.domain.model.audit.summary.AuditSummaryDto;
import giis.ips.domain.model.dashboard.DateRange;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Lo que consulta el auditor externo. Todo sale sin datos personales: las personas, con su seudónimo
 * ({@link Pseudonymizer}), y los DNI, IBAN, correos y teléfonos, ocultos ({@link AuditEntryProtector}).
 */
public interface AuditService {

    /** Una página del registro con los criterios y el orden pedidos. */
    Page<AuditEntryDto> search(AuditFilter filter, Pageable pageable);

    /** Los seudónimos de quienes aparecen en el registro, para filtrar por ellos, en orden. */
    List<String> actors();

    /** El usuario del registro con ese seudónimo, para filtrar por él. */
    Optional<Long> actorId(String pseudonym);

    /**
     * Las partes marcadas como fichero, con los textos en el idioma pedido. La exportación queda a su vez registrada a
     * nombre de quien la pide.
     *
     * @throws ValidationException si no se ha marcado nada que admita el formato
     */
    AuditExport export(ExportRequest request, Locale locale) throws ValidationException;

    /** Resúmenes del club en el rango, ambos días incluidos. */
    AuditSummaryDto summary(DateRange range);

    /** Periodo que se ve si no se elige otro: el mes en curso, del día 1 a hoy. */
    DateRange defaultRange();
}
