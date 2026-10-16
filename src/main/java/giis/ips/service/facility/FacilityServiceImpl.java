package giis.ips.service.facility;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.facility.FacilityDto;
import lombok.RequiredArgsConstructor;
import giis.ips.domain.model.facility.FacilityType;
import giis.ips.domain.model.facility.pool.NewPoolMeasurementDto;
import giis.ips.domain.model.facility.pool.PoolMeasurementDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Service
@Transactional
public class FacilityServiceImpl implements FacilityService {

    private final static Logger logger = LoggerFactory.getLogger(FacilityServiceImpl.class);

    private final static BigDecimal MAX_PH = new BigDecimal("14");
    private final static BigDecimal MAX_FREE_CHLORINE = new BigDecimal("999.99");
    private final static BigDecimal MAX_LEVEL = new BigDecimal("9999.99");

    private final FacilityDao facilityDao;

    private final Clock clock;

    public FacilityServiceImpl(FacilityDao facilityDao, Clock clock) {
        this.facilityDao = facilityDao;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public List<FacilityDto> getFacilities(FacilityType type) {
        logger.info("Fetching facilities with type filter: {}", type);
        List<FacilityDto> facilities = type == FacilityType.POOL
                ? facilityDao.getAllPools()
                : facilityDao.getAll().stream().filter(f -> type == null || f.type() == type).toList();

        return facilities.stream()
                .sorted(Comparator.comparing(FacilityDto::name))
                .toList();
    }

    @Override
    public void registerMeasurement(long facilityId, long userId, NewPoolMeasurementDto measurement)
            throws ApplicationException {
        logger.info("Registering pool measurement for facility {} by user {}", facilityId, userId);

        checkPool(facilityId);
        checkMeasurement(measurement);

        facilityDao.measurePoolLevels(new PoolMeasurementDto(
                null,
                measurement.ph(),
                measurement.freeChlorine(),
                measurement.alcalinity(),
                measurement.cyanuricAcid(),
                measurement.calciumHardness(),
                LocalDateTime.now(clock),
                facilityId,
                userId
        ));
    }

    @Override
    @Transactional(readOnly = true)
    public List<FacilityDto> listFacilities() {
        logger.info("Fetching all facilities");
        return facilityDao.getAll();
    }

    private void checkPool(long facilityId) throws ApplicationException {
        FacilityDto facility = facilityDao.getById(facilityId)
                .orElseThrow(() -> new NotFoundException("facility.notFound"));
        if (facility.type() != FacilityType.POOL)
            throw new ApplicationException("facility.notPool");
    }

    private void checkMeasurement(NewPoolMeasurementDto m) throws ValidationException {
        if (!inRange(m.ph(), MAX_PH))
            throw new ValidationException("measurement.invalidPh");

        if (!inRange(m.freeChlorine(), MAX_FREE_CHLORINE)
                || !inRange(m.alcalinity(), MAX_LEVEL)
                || !inRange(m.cyanuricAcid(), MAX_LEVEL)
                || !inRange(m.calciumHardness(), MAX_LEVEL))
            throw new ValidationException("measurement.invalidLevel");
    }

    private static boolean inRange(BigDecimal value, BigDecimal max) {
        return value != null && value.signum() >= 0 && value.compareTo(max) <= 0;
    }
}
