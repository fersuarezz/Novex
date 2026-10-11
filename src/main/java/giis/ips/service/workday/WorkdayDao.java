package giis.ips.service.workday;

import giis.ips.domain.model.workday.WorkdayDto;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface WorkdayDao {


    /**
     * Jornadas de los usuarios indicados cuyo contrato esta vigente en la fecha dada.
     */
    List<WorkdayDto> getActiveOn(Collection<Long> userIds, LocalDate date);

    long create(WorkdayDto workday);

}
