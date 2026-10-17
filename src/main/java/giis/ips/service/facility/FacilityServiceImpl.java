package giis.ips.service.facility;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.facility.FacilityType;
import giis.ips.domain.model.facility.pool.NewPoolMeasurementDto;
import giis.ips.domain.model.facility.pool.PoolMeasurementDto;
import giis.ips.domain.model.ticket.NewTicketDto;
import giis.ips.domain.model.ticket.TicketType;
import giis.ips.service.ticket.TicketService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
public class FacilityServiceImpl implements FacilityService {

    private final static Logger logger = LoggerFactory.getLogger(FacilityServiceImpl.class);

    private final static BigDecimal MAX_PH = new BigDecimal("14");
    private final static BigDecimal MAX_FREE_CHLORINE = new BigDecimal("999.99");
    private final static BigDecimal MAX_LEVEL = new BigDecimal("9999.99");

    private final static BigDecimal PH_LOW_THRESHOLD = new BigDecimal("6.0");
    private final static BigDecimal PH_HIGH_THRESHOLD = new BigDecimal("9.0");
    private final static BigDecimal ALCHALINITY_LOW_THRESHOLD = new BigDecimal("40");
    private final static BigDecimal ALCHALINITY_HIGH_THRESHOLD = new BigDecimal("200");
    private final static BigDecimal CHLORINE_LOW_THRESHOLD = new BigDecimal("0");
    private final static BigDecimal CHLORINE_HIGH_THRESHOLD = new BigDecimal("5.0");
    private final static BigDecimal ACIDITY_LOW_THRESHOLD = new BigDecimal("0");
    private final static BigDecimal ACIDITY_HIGH_THRESHOLD = new BigDecimal("75.0");
    private final static BigDecimal CALCIUM_LOW_THRESHOLD = new BigDecimal("50");
    private final static BigDecimal CALCIUM_HIGH_THRESHOLD = new BigDecimal("899");

    private final FacilityDao facilityDao;
    private final TicketService ticketService;

    private final Clock clock;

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

        long id = facilityDao.measurePoolLevels(new PoolMeasurementDto(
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

        checkIfTicketIsRequired(measurement, facilityId, id, userId);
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

    private void checkIfTicketIsRequired(NewPoolMeasurementDto measurement, long facilityId, long measurementId,
                                         long userId) throws ApplicationException {
        List<String> problems = new ArrayList<>();

        if (outOfRange(measurement.ph(), PH_LOW_THRESHOLD, PH_HIGH_THRESHOLD))
            problems.add("pH fuera de rango (" + measurement.ph() + ")");

        if (outOfRange(measurement.freeChlorine(), CHLORINE_LOW_THRESHOLD, CHLORINE_HIGH_THRESHOLD))
            problems.add("cloro libre fuera de rango (" + measurement.freeChlorine() + ")");

        if (outOfRange(measurement.alcalinity(), ALCHALINITY_LOW_THRESHOLD, ALCHALINITY_HIGH_THRESHOLD))
            problems.add("alcalinidad fuera de rango (" + measurement.alcalinity() + ")");

        if (outOfRange(measurement.cyanuricAcid(), ACIDITY_LOW_THRESHOLD, ACIDITY_HIGH_THRESHOLD))
            problems.add("ácido cianúrico fuera de rango (" + measurement.cyanuricAcid() + ")");

        if (outOfRange(measurement.calciumHardness(), CALCIUM_LOW_THRESHOLD, CALCIUM_HIGH_THRESHOLD))
            problems.add("dureza cálcica fuera de rango (" + measurement.calciumHardness() + ")");

        if (!problems.isEmpty()) {
            logger.warn("Measurement {} on facility {} out of range: {}", measurementId, facilityId, problems);
            ticketService.report(userId, new NewTicketDto(
                    TicketType.WATER_QUALITY,
                    facilityId,
                    String.join("; ", problems),
                    measurementId
            ));
        }
    }

    private static boolean outOfRange(BigDecimal value, BigDecimal low, BigDecimal high) {
        return value.compareTo(low) < 0 || value.compareTo(high) > 0;
    }

    private static boolean inRange(BigDecimal value, BigDecimal max) {
        return value != null && value.signum() >= 0 && value.compareTo(max) <= 0;
    }
}
