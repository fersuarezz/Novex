package giis.ips.service.absence;

import giis.ips.domain.model.absence.*;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AbsenceRequestDao {

    List<AbsenceRequestDto> findApprovedCovering(LocalDate date);
    boolean hasApprovedCovering(long userId, LocalDate date);
    boolean existsOverlap(long userId, LocalDate start, LocalDate end);

    int usedDays(long userId, AbsenceType type, AbsencePeriod period);
    List<AbsenceRequestDto> findOverlapping(Collection<Long> userIds, AbsenceStatus status, LocalDate start, LocalDate end);
    long insert(NewAbsenceRequestDto dto, int days, AbsenceStatus status, String reason);

    List<AbsenceRequestDto> findByRequester(long userId);
    Optional<AbsenceRequestDto> findById(long id);
    List<PendingAbsenceDto> findPending();

    boolean cancel(long id, long requesterId);
    boolean resolve(long id, AbsenceStatus status, String reason, Long approverId);
}