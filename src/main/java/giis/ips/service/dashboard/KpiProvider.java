package giis.ips.service.dashboard;

import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.KpiDto;
import giis.ips.domain.model.dashboard.KpiKey;

public interface KpiProvider {
    KpiKey key();
    KpiDto compute(DateRange range);
}
