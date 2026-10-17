package giis.ips.service.facility;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.facility.FacilityType;
import giis.ips.domain.model.facility.pool.NewPoolMeasurementDto;
import giis.ips.domain.model.facility.pool.PoolMeasurementDto;
import giis.ips.service.ticket.TicketService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FacilityServiceImplTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 10, 14, 9, 30);

    @Mock
    private FacilityDao facilityDao;

    @Mock
    private TicketService ticketService;

    private FacilityServiceImpl service;

    private final FacilityDto piscina = new FacilityDto(1, "Piscina Centro", FacilityType.POOL, 1L);
    private final FacilityDto gimnasio = new FacilityDto(5, "Gimnasio", FacilityType.OTHER, null);

    @BeforeEach
    void setUp() {
        ZoneId zona = ZoneId.systemDefault();
        Clock clock = Clock.fixed(AHORA.atZone(zona).toInstant(), zona);
        service = new FacilityServiceImpl(facilityDao, ticketService, clock);
    }

    @Test
    void listaTodasLasInstalaciones() {
        FacilityDto piscina = new FacilityDto(5L, "Piscina", FacilityType.POOL, null);
        FacilityDto conEquipo = new FacilityDto(6L, "Gimnasio", FacilityType.OTHER, 1L);
        when(facilityDao.getAll()).thenReturn(List.of(piscina, conEquipo));

        assertEquals(List.of(piscina, conEquipo), service.listFacilities());
    }

    @Test
    void sinFiltroDevuelveTodasOrdenadasPorNombre() {
        when(facilityDao.getAll()).thenReturn(List.of(piscina, gimnasio));

        assertEquals(List.of(gimnasio, piscina), service.getFacilities(null));
    }

    @Test
    void filtroPiscinaDevuelveSoloPiscinas() {
        when(facilityDao.getAllPools()).thenReturn(List.of(piscina));

        assertEquals(List.of(piscina), service.getFacilities(FacilityType.POOL));
        verify(facilityDao, never()).getAll();
    }

    @Test
    void filtroOtrasExcluyePiscinas() {
        when(facilityDao.getAll()).thenReturn(List.of(piscina, gimnasio));

        assertEquals(List.of(gimnasio), service.getFacilities(FacilityType.OTHER));
    }

    @Test
    void noRegistraMedicionEnInstalacionInexistente() {
        when(facilityDao.getById(99)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.registerMeasurement(99, 2, medicion("7.4", "1.2")));
        verify(facilityDao, never()).measurePoolLevels(any());
    }

    @Test
    void registraLaMedicionConElUsuarioYLaHoraActual() throws ApplicationException {
        when(facilityDao.getById(1)).thenReturn(Optional.of(piscina));

        service.registerMeasurement(1, 2, medicion("7.4", "1.2"));

        ArgumentCaptor<PoolMeasurementDto> captor = ArgumentCaptor.forClass(PoolMeasurementDto.class);
        verify(facilityDao).measurePoolLevels(captor.capture());
        PoolMeasurementDto guardada = captor.getValue();
        assertEquals(new BigDecimal("7.4"), guardada.ph());
        assertEquals(AHORA, guardada.measuredAt());
        assertEquals(1L, guardada.facilityId());
        assertEquals(2L, guardada.userId());
    }

    @Test
    void noRegistraMedicionEnInstalacionQueNoEsPiscina() {
        when(facilityDao.getById(5)).thenReturn(Optional.of(gimnasio));

        ApplicationException e = assertThrows(ApplicationException.class,
                () -> service.registerMeasurement(5, 2, medicion("7.4", "1.2")));
        assertEquals("facility.notPool", e.getKey());
        verify(facilityDao, never()).measurePoolLevels(any());
    }

    @Test
    void phFueraDeRangoFalla() {
        when(facilityDao.getById(1)).thenReturn(Optional.of(piscina));

        ValidationException e = assertThrows(ValidationException.class,
                () -> service.registerMeasurement(1, 2, medicion("14.01", "1.2")));
        assertEquals("measurement.invalidPh", e.getKey());
        verify(facilityDao, never()).measurePoolLevels(any());
    }

    @Test
    void nivelNegativoFalla() {
        when(facilityDao.getById(1)).thenReturn(Optional.of(piscina));

        ValidationException e = assertThrows(ValidationException.class,
                () -> service.registerMeasurement(1, 2, medicion("7.4", "-0.1")));
        assertEquals("measurement.invalidLevel", e.getKey());
    }

    private static NewPoolMeasurementDto medicion(String ph, String cloro) {
        return new NewPoolMeasurementDto(new BigDecimal(ph), new BigDecimal(cloro),
                new BigDecimal("100"), new BigDecimal("40"), new BigDecimal("250"));
    }
}
