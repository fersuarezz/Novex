package giis.ips.service.facility;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.facility.FacilityType;
import giis.ips.domain.model.facility.pool.NewPoolMeasurementDto;

import java.util.List;

public interface FacilityService {

    List<FacilityDto> getFacilities(FacilityType type);

    void registerMeasurement(long facilityId, long userId, NewPoolMeasurementDto measurement) throws ApplicationException;
    List<FacilityDto> listFacilities();
}
