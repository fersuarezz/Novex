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

    List<WorkdayDto> getActiveOn(LocalDate date);

    /**
     * Jornadas de los usuarios indicados cuyo contrato se solapa con el rango [start, end].
     */
    List<WorkdayDto> getActiveBetween(Collection<Long> userIds, LocalDate start, LocalDate end);

    long create(WorkdayDto workday);
}