package giis.ips.service.pass;

import giis.ips.domain.model.facility.FacilityType;
import giis.ips.domain.model.pass.PassDto;

import java.util.List;
import java.util.Optional;

public interface PassDao {
    long addPass(long userId, FacilityType facilityType, int uses, long paymentId);
    int useOnce(long passId);
    Optional<Integer> usesRemaining(long passId);
    List<PassDto> getPassesByUserId(long userId);
}
