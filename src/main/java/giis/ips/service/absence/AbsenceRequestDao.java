package giis.ips.service.absence;

import giis.ips.domain.model.absence.AbsenceDto;
import java.time.LocalDate;
import java.util.List;

public interface AbsenceRequestDao {

    List<AbsenceDto> findApprovedCovering(LocalDate date);
    boolean hasApprovedCovering(long userId, LocalDate date);
}