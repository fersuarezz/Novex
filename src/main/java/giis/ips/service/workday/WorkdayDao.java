package giis.ips.service.workday;

import giis.ips.domain.model.workday.WorkdayDto;

public interface WorkdayDao {

    long create(WorkdayDto workday);

}
