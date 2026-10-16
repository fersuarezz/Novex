package giis.ips.service.facility;

import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.facility.FacilityType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class FacilityServiceImplTest {
    @Mock private FacilityDao facilityDao;
    private FacilityService service;

    @BeforeEach
    void setUp() {
        service = new FacilityServiceImpl(facilityDao);
    }

    @Test
    void listaTodasLasInstalaciones() {
        FacilityDto piscina = new FacilityDto(5L, "Piscina", FacilityType.POOL, null);
        FacilityDto conEquipo = new FacilityDto(6L, "Gimnasio", FacilityType.OTHER, 1L);
        when(facilityDao.getAll()).thenReturn(List.of(piscina, conEquipo));

        assertEquals(List.of(piscina, conEquipo), service.listFacilities());
    }
}
