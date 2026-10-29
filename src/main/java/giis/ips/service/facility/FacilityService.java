package giis.ips.service.facility;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.facility.NewFacilityDto;
import giis.ips.domain.model.facility.pool.NewPoolMeasurementDto;
import giis.ips.domain.model.facility.pool.PoolMeasurementHistoryDto;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface FacilityService {

    List<FacilityDto> getFacilities(String type, long userId);

    List<FacilityTypeDto> getFacilityTypes();

    /**
     * Da de alta un tipo de instalación con un nombre que no esté en uso.
     */
    void createFacilityType(FacilityTypeDto type) throws ApplicationException;

    /**
     * Da de alta una instalación con un nombre que no esté en uso, de uno de los tipos existentes y con aforo.
     *
     * @return identificador de la instalación creada
     */
    long createFacility(NewFacilityDto facility) throws ApplicationException;

    Optional<Long> registerMeasurement(long facilityId, long userId, NewPoolMeasurementDto measurement) throws ApplicationException;
    Set<Long> getMeasurablePoolIds(long userId);

    List<FacilityDto> listFacilities();

    FacilityDto getPool(long facilityId) throws ApplicationException;

    /**
     * Instalación que el usuario puede consultar: cualquiera si es administrador o cliente y, si no, solo las de su equipo.
     */
    FacilityDto getFacility(long facilityId, long userId) throws ApplicationException;

    List<PoolMeasurementHistoryDto> getMeasurementHistory(long facilityId, long userId) throws ApplicationException;
}
