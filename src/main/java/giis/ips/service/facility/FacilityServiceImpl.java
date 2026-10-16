package giis.ips.service.facility;

import giis.ips.domain.model.facility.FacilityDto;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class FacilityServiceImpl implements FacilityService {

    private final static Logger logger = LoggerFactory.getLogger(FacilityServiceImpl.class);

    private final FacilityDao facilityDao;

    @Override
    @Transactional(readOnly = true)
    public List<FacilityDto> listFacilities() {
        logger.info("Fetching all facilities");
        return facilityDao.getAll();
    }
}
