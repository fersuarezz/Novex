package giis.ips.service.workday;

import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.workday.WorkdayDto;

public interface WorkdayService {

    void save(long userId, WorkdayDto workday, boolean overwriteConfirmed) throws ValidationException;

    boolean isChange(long userId, WorkdayDto workday);
}
