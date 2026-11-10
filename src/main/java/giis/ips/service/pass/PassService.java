package giis.ips.service.pass;

import giis.ips.domain.exception.ForbiddenException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.pass.NewPassDto;
import giis.ips.domain.model.pass.PassDto;
import giis.ips.domain.model.pass.PassPurchaseDto;
import giis.ips.domain.model.pass.PassTypeDto;

import java.util.List;

public interface PassService {
    PassPurchaseDto consultPrice(long clientId, List<NewPassDto> passes) throws ForbiddenException, ValidationException;
    PassPurchaseDto buyPasses(long clientId, List<NewPassDto> passes) throws ForbiddenException, ValidationException;
    List<PassDto> getPasses(long clientId) throws ForbiddenException;
    List<PassDto> getPasses(long clientId, String facilityType) throws ForbiddenException;
    List<PassTypeDto> getPassTypes();

    /**
     * Tipos de instalación de los que se pueden comprar bonos: los que se reservan.
     */
    List<FacilityTypeDto> getPassFacilityTypes();
}
