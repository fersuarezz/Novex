package giis.ips.service.absence;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.model.absence.*;


import java.util.List;

public interface AbsenceRequestService {
    AbsenceRequestResult createAbsenceRequest(NewAbsenceRequestDto absenceRequestDto) throws ApplicationException;

    List<AbsenceRequestDto> listMine(long userId);
    List<AbsenceBalanceDto> balances(long userId, AbsencePeriod period);
    void cancel(long requestId, long userId) throws ApplicationException;

    List<PendingAbsenceDto> listPending();
    void approve(long requestId, long adminId, String reason) throws ApplicationException;
    void reject(long requestId, long adminId, String reason) throws ApplicationException;
}

