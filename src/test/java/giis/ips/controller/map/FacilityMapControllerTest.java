package giis.ips.controller.map;

import giis.ips.config.ClubHours;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.model.facility.BookType;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.facility.map.FacilityMapItemDto;
import giis.ips.domain.model.facility.map.FacilityStatus;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.security.ProfileSession;
import giis.ips.service.facility.FacilityMapService;
import giis.ips.service.facility.FacilityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;

import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class FacilityMapControllerTest {

    private static final FacilityTypeDto POOL = new FacilityTypeDto("POOL", BookType.INDIVIDUAL);

    private final FacilityMapService mapService = mock(FacilityMapService.class);
    private final ProfileSession session = mock(ProfileSession.class);
    private final FacilityService facilityService = mock(FacilityService.class);
    private final ExtendedModelMap model = new ExtendedModelMap();
    private FacilityMapController controller;

    @BeforeEach
    void setUp() throws Exception {
        controller = new FacilityMapController(mapService, session, facilityService,
                new ClubHours(LocalTime.of(8, 0), LocalTime.of(22, 0)));
        when(facilityService.getFacilityTypes()).thenReturn(List.of(POOL));
    }

    @Test
    void conSesionPideElMapaConLosFiltrosYComoAdminSiLoEs() throws Exception {
        List<FacilityMapItemDto> items = List.of(mock(FacilityMapItemDto.class));
        when(session.getCurrentUser()).thenReturn(Optional.of(new UserDto(3, "Ana", "Pérez", true)));
        when(session.getCurrentRoles()).thenReturn(Set.of(Role.ADMIN));
        when(mapService.getMap(3, "POOL", FacilityStatus.OPEN, true, true)).thenReturn(items);

        String view = controller.getMap("POOL", FacilityStatus.OPEN, true, model);

        assertEquals("map/map", view);
        assertEquals(items, model.get("items"));
        assertEquals(List.of(POOL), model.get("types"));
        assertEquals("POOL", model.get("selectedType"));
        assertEquals(FacilityStatus.OPEN, model.get("selectedStatus"));
        assertEquals(true, model.get("selectedMine"));
        assertFalse(((List<?>) model.get("filterStatuses")).contains(FacilityStatus.MINE));
    }

    @Test
    void sinSesionElMapaVieneVacioYSinConsultarElServicio() throws Exception {
        when(session.getCurrentUser()).thenReturn(Optional.empty());

        controller.getMap(null, null, false, model);

        assertEquals(List.of(), model.get("items"));
        verifyNoInteractions(mapService);
    }

    @Test
    void unTipoDesconocidoEsUnError() {
        ApplicationException error = assertThrows(ApplicationException.class,
                () -> controller.getMap("NOPE", null, false, model));

        assertEquals("facility.unknownType", error.getKey());
    }
}
