package giis.ips.service.facility;

import giis.ips.domain.model.facility.FacilityDto;

import java.util.List;

public interface FacilityDao { 
    List<FacilityDto> getAll();
    List<FacilityDto> getAvailableFacilities();
    boolean exists(long facilityId);
}
