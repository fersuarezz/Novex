package giis.ips.service.facility;

import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.facility.map.FacilityMapDto;
import giis.ips.domain.model.facility.NewFacilityDto;
import giis.ips.domain.model.facility.pool.PoolMeasurementDto;

import java.util.List;
import java.util.Optional;

public interface FacilityDao { 
    List<FacilityDto> getAll();
    List<FacilityTypeDto> getAllTypes();
    List<FacilityDto> getAvailableFacilities();
    boolean exists(long facilityId);
    boolean existsByName(String name);
    long insert(NewFacilityDto facility);
    boolean existsTypeByName(String name);
    void insertType(FacilityTypeDto type);
    List<FacilityDto> getAllPools();
    Optional<FacilityDto> getById(long id);
    long measurePoolLevels(PoolMeasurementDto measurement);
    List<PoolMeasurementDto> getPoolMeasurements(long facilityId);
    List<FacilityMapDto> getFacilitiesForMap();
}
