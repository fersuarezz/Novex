package giis.ips.service.pass;

import giis.ips.domain.model.pass.PassDto;
import giis.ips.domain.model.pass.PassTypeDto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface PassDao {
    long addPass(long clientId, String facilityType, int uses, long paymentId);
    int useOnce(long passId);
    Optional<Integer> usesRemaining(long passId);
    List<PassDto> getPassesByClientId(long clientId);
    List<PassTypeDto> getPassTypes();
    Map<Integer, BigDecimal> getPriceByUsesMap();
    long addPassType(int uses, BigDecimal basePrice);
    int updatePassType(long passTypeId, int uses, BigDecimal basePrice);
    int deletePassType(long passTypeId);
}
