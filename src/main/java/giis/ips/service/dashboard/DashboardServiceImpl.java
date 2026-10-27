package giis.ips.service.dashboard;

import giis.ips.domain.model.dashboard.DashboardDto;
import giis.ips.domain.model.dashboard.DashboardPeriod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

public class DashboardServiceImpl implements DashboardService {

    private final static Logger logger = LoggerFactory.getLogger(DashboardServiceImpl.class);

    private final List<KpiProvider> kpiProviders;

    public DashboardServiceImpl(List<KpiProvider> kpiProviders) {
        checkUniqueKeys(kpiProviders);
        this.kpiProviders = kpiProviders.stream()
                .sorted(Comparator.comparing(KpiProvider::key)).toList();
    }

    @Override
    public DashboardDto getDashboard(DashboardPeriod period, LocalDate date) {
        logger.info("Getting dashboard for period {} and date {}", period, date);

        var range = period.rangeContaining(date);
        var kpis = kpiProviders.stream()
                .map(provider -> provider.compute(range))
                .toList();

        return new DashboardDto(period, range, kpis);
    }

    private void checkUniqueKeys(List<KpiProvider> kpiProviders) {
        long uniqueKeysCount = kpiProviders.stream()
                .map(KpiProvider::key)
                .distinct()
                .count();
        if (uniqueKeysCount != kpiProviders.size()) {
            throw new IllegalArgumentException("Duplicate KPI provider keys found. Each KPI provider must have a unique key.");
        }
    }
}
