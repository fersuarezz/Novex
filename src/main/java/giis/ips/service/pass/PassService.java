package giis.ips.service.pass;

import giis.ips.domain.exception.ForbiddenException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.pass.NewPassDto;
import giis.ips.domain.model.pass.PassDto;
import giis.ips.domain.model.pass.PassPurchaseDto;
import giis.ips.domain.model.pass.PassTypeDto;

import java.math.BigDecimal;
import java.util.List;

public interface PassService {
    PassPurchaseDto consultPrice(long clientId, List<NewPassDto> passes) throws ForbiddenException, ValidationException;
    PassPurchaseDto buyPasses(long clientId, List<NewPassDto> passes) throws ForbiddenException, ValidationException;
    List<PassDto> getPasses(long clientId) throws ForbiddenException;
    List<PassDto> getPasses(long clientId, String facilityType) throws ForbiddenException;
    List<PassTypeDto> getPassTypes();
    long createPassType(int uses, BigDecimal basePrice) throws ValidationException;
    void updatePassType(long passTypeId, int uses, BigDecimal basePrice) throws ValidationException, NotFoundException;
    void deletePassType(long passTypeId) throws NotFoundException;
}
