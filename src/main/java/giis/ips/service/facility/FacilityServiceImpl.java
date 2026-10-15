package giis.ips.service.facility;

import giis.ips.domain.model.facility.FacilityDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class FacilityServiceImpl implements FacilityService {
    private final FacilityDao facilityDao;

    @Override
    @Transactional(readOnly = true)
    public List<FacilityDto> listFacilities() {
        return facilityDao.getAll();
    }
}
