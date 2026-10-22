package giis.ips.service.workday;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.exception.WorkdayOverwriteException;
import giis.ips.domain.model.workday.WorkdayDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class WorkdayServiceImpl implements WorkdayService {

    private static final Logger logger = LoggerFactory.getLogger(WorkdayServiceImpl.class);

    private final WorkdayDao workdayDao;
    private final WorkdayValidator workdayValidator;

    public WorkdayServiceImpl(WorkdayDao workdayDao, WorkdayValidator workdayValidator) {
        this.workdayDao = workdayDao;
        this.workdayValidator = workdayValidator;
    }

    @Override
    @Transactional(rollbackFor = ApplicationException.class)
    public void save(long userId, WorkdayDto workday, boolean overwriteConfirmed) throws ValidationException {
        logger.info("Saving workday for user with ID: {}", userId);

        WorkdayDto newWorkday = workday.withUserId(userId);
        workdayValidator.validate(newWorkday);

        List<WorkdayDto> overlapping =
                workdayDao.getOverlapping(userId, newWorkday.contractStartDate(), newWorkday.contractEndDate());
        if (overlapping.size() > 1)
            throw new ValidationException("workday.overlappingWorkdays");

        if (overlapping.isEmpty()) {
            workdayDao.create(newWorkday);
            return;
        }

        WorkdayDto existing = overlapping.get(0);
        WorkdayDto updated = newWorkday.withId(existing.id());
        if (updated.equals(existing))
            return;

        boolean overwritesAnotherWorkday = !existing.id().equals(newWorkday.id());
        if (overwritesAnotherWorkday && !overwriteConfirmed)
            throw new WorkdayOverwriteException(existing, newWorkday);

        workdayDao.update(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isChange(long userId, WorkdayDto workday) {
        logger.info("Checking if workday has changed for user with ID: {}", userId);

        WorkdayDto candidate = workday.withUserId(userId);
        List<WorkdayDto> overlapping = workdayDao.getOverlapping(userId, candidate.contractStartDate(), candidate.contractEndDate());
        return overlapping.size() != 1 || !candidate.withId(overlapping.get(0).id()).equals(overlapping.get(0));
    }
}
