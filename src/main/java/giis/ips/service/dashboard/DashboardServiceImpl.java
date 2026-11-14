package giis.ips.service.dashboard;

import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.dashboard.ComparedSeriesDto;
import giis.ips.domain.model.dashboard.ComparisonDto;
import giis.ips.domain.model.dashboard.DashboardDto;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DashboardPeriod;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.KpiDto;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.service.facility.FacilityDao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class DashboardServiceImpl implements DashboardService {

    private static final Logger logger = LoggerFactory.getLogger(DashboardServiceImpl.class);

    private final List<KpiProvider> kpiProviders;
    private final FacilityDao facilityDao;
    private final Clock clock;

    /** Spring inyecta todos los {@link KpiProvider} del contexto; se ordenan según su {@code KpiKey}. */
    public DashboardServiceImpl(List<KpiProvider> kpiProviders, FacilityDao facilityDao, Clock clock) {
        checkUniqueKeys(kpiProviders);
        this.kpiProviders = kpiProviders.stream()
                .sorted(Comparator.comparing(KpiProvider::key)).toList();
        this.facilityDao = facilityDao;
        this.clock = clock;
    }

    @Override
    public DashboardDto getDashboard(DashboardPeriod period, DashboardFilter filter) throws NotFoundException {
        return build(period, period.rangeUpTo(LocalDate.now(clock)), filter);
    }

    @Override
    public DateRange rangeOf(DashboardPeriod period) {
        return period.rangeUpTo(LocalDate.now(clock));
    }

    @Override
    public DashboardDto getDashboardInRange(DateRange range, DashboardFilter filter) throws NotFoundException {
        return build(null, range, filter);
    }

    @Override
    public ComparisonDto compare(DateRange range, List<DashboardFilter> filters) throws NotFoundException {
        if (filters.size() < ComparisonDto.MIN_SERIES || filters.size() > ComparisonDto.MAX_SERIES) {
            throw new IllegalArgumentException("Se comparan entre " + ComparisonDto.MIN_SERIES + " y "
                    + ComparisonDto.MAX_SERIES + " elementos, no " + filters.size());
        }
        List<ComparedSeriesDto> series = new ArrayList<>();
        for (DashboardFilter filter : filters) {
            DashboardFilter valid = validate(filter);
            series.add(new ComparedSeriesDto(valid, computeKpis(range, valid)));
        }
        return new ComparisonDto(range, series);
    }

    private DashboardDto build(DashboardPeriod period, DateRange range, DashboardFilter filter) throws NotFoundException {
        DashboardFilter validFilter = validate(filter);
        logger.debug("Dashboard de {} ({}) con filtro {}", period, range, validFilter);
        return new DashboardDto(period, range, validFilter, computeKpis(range, validFilter));
    }

    private List<KpiDto> computeKpis(DateRange range, DashboardFilter validFilter) {
        return kpiProviders.stream()
                .filter(provider -> provider.activity() == null || validFilter.includes(provider.activity()))
                .map(provider -> computeSafely(provider, range, validFilter))
                .toList();
    }

    /**
     * Cada KPI lee tablas de otras HU que aún cambian: si uno falla, se registra el error y su tarjeta sale como
     * no disponible en lugar de tumbar todo el dashboard.
     */
    private static KpiDto computeSafely(KpiProvider provider, DateRange range, DashboardFilter filter) {
        try {
            return provider.compute(range, filter);
        } catch (RuntimeException e) {
            logger.error("No se pudo calcular el KPI {}", provider.key(), e);
            return KpiDto.unavailable(provider.key());
        }
    }

    /**
     * Comprueba que lo filtrado existe. Si se elige una instalación, su tipo sustituye al del filtro: así los KPIs
     * que solo entienden de tipos (los bonos) también respetan la instalación elegida.
     */
    private DashboardFilter validate(DashboardFilter filter) throws NotFoundException {
        if (filter.facilityId() != null) {
            FacilityDto facility = facilityDao.getById(filter.facilityId())
                    .orElseThrow(() -> new NotFoundException("facility.notFound"));
            return filter.withFacility(facility.id(), facility.type().name());
        }
        if (filter.facilityType() != null && !facilityDao.existsTypeByName(filter.facilityType())) {
            throw new NotFoundException("facilityType.notFound");
        }
        return filter;
    }

    private static void checkUniqueKeys(List<KpiProvider> kpiProviders) {
        long uniqueKeysCount = kpiProviders.stream()
                .map(KpiProvider::key)
                .distinct()
                .count();
        if (uniqueKeysCount != kpiProviders.size()) {
            throw new IllegalArgumentException("Duplicate KPI provider keys found. Each KPI provider must have a unique key.");
        }
    }
}
