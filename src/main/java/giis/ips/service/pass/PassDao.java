package giis.ips.service.pass;

import giis.ips.domain.model.pass.PassDto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface PassDao {
    long addPass(long clientId, String facilityType, int uses, long paymentId);
    int useOnce(long passId);
    Optional<Integer> usesRemaining(long passId);
    List<PassDto> getPassesByClientId(long clientId);
    long addPassType(int uses, BigDecimal basePrice);
    int setBasePrice(long passTypeId, BigDecimal basePrice);
}
