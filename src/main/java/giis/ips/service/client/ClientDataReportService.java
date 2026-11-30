package giis.ips.service.client;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.model.client.ClientDataReport;

/**
 * Reúne todos los datos que el club guarda de un socio: los personales y los de su actividad.
 */
public interface ClientDataReportService {

    /**
     * @throws ApplicationException si no es socio
     */
    ClientDataReport getReport(long clientId) throws ApplicationException;
}
