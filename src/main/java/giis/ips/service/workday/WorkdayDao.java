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
    List<WorkdayDto> getActiveOn(long userId, LocalDate date);
    List<WorkdayDto> getActiveOn(LocalDate date);

    /**
     * Jornadas de los usuarios indicados cuyo contrato se solapa con el rango [start, end].
     */
    List<WorkdayDto> getActiveBetween(Collection<Long> userIds, LocalDate start, LocalDate end);


    /**
     * Todas las jornadas (pasadas, vigentes y futuras) de los usuarios indicados, ordenadas por usuario y fecha de inicio.
     */
    List<WorkdayDto> getAllByUsers(Collection<Long> userIds);

    List<WorkdayDto> getOverlapping(long userId, LocalDate from, LocalDate to);
    List<WorkdayDto> getOverlapping(Collection<Long> userIds, LocalDate from, LocalDate to);

    long create(WorkdayDto workday);

    void update(WorkdayDto workday);

    boolean delete(long id);

}
