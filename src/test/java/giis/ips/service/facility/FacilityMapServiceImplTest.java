package giis.ips.service.facility;

import giis.ips.config.ClubHours;
import giis.ips.domain.model.booking.BookingSlotDto;
import giis.ips.domain.model.event.EventDto;
import giis.ips.domain.model.event.EventType;
import giis.ips.domain.model.facility.BookType;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.facility.map.FacilityMapDto;
import giis.ips.domain.model.facility.map.FacilityMapItemDto;
import giis.ips.domain.model.facility.map.FacilityStatus;
import giis.ips.service.booking.BookingDao;
import giis.ips.service.event.EventDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class FacilityMapServiceImplTest {
    private static final FacilityTypeDto POOL = new FacilityTypeDto("POOL", BookType.NONE);
    private static final FacilityTypeDto GYM = new FacilityTypeDto("GYM", BookType.PASS);
    private static final FacilityTypeDto PADEL = new FacilityTypeDto("PADEL", BookType.BOOKING);

    private static final Set<DayOfWeek> LUNES_A_SABADO = EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.SATURDAY);

    private static final ClubHours HORARIO = new ClubHours(LocalTime.of(8, 0), LocalTime.of(22, 0));

    /** Martes 10 de noviembre a las 10:15: el Aquagym (10:00-10:45) está en marcha en la piscina. */
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 10, 10, 15);
    private static final long CLIENTE = 20;

    @Mock
    private FacilityDao facilityDao;

    @Mock
    private EventDao eventDao;

    @Mock
    private BookingDao bookingDao;

    private FacilityMapServiceImpl service;

    private final FacilityMapDto piscina = new FacilityMapDto(1, "Piscina Centro", POOL, 43.531576, -5.638463, null);
    private final FacilityMapDto gimnasio = new FacilityMapDto(5, "Gimnasio", GYM, 43.531263, -5.642769, null);
    private final FacilityMapDto padel = new FacilityMapDto(6, "Pistas de Padel", PADEL, 43.533104, -5.638934, null);

    private final EventDto aquagym = new EventDto(2, "Aquagym", EventType.COURSE,
            LocalDate.of(2026, 11, 10), LocalDate.of(2026, 11, 10), LUNES_A_SABADO, LocalTime.of(10, 0), LocalTime.of(10, 45), 1);
    private final EventDto natacion = new EventDto(1, "Cursillo de natacion", EventType.COURSE,
            LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 30), LUNES_A_SABADO, LocalTime.of(17, 0), LocalTime.of(18, 0), 1);
    private final EventDto spinning = new EventDto(3, "Spinning", EventType.COURSE,
            LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 27), LUNES_A_SABADO, LocalTime.of(19, 0), LocalTime.of(20, 0), 5);

    @BeforeEach
    void setUp() {
        service = serviceAt(AHORA);

        lenient().when(facilityDao.getFacilitiesForMap()).thenReturn(List.of(gimnasio, piscina, padel));
        lenient().when(eventDao.getCoursesOn(any())).thenReturn(List.of(aquagym, natacion, spinning));
        // El cliente tiene reservas en la piscina y el pádel, pero en otros días: no afectan al estado de hoy
        lenient().when(bookingDao.getBookingsOnOrOf(any(), anyLong())).thenReturn(List.of(
                new BookingSlotDto(6, CLIENTE, LocalDateTime.of(2026, 11, 11, 18, 0)),
                new BookingSlotDto(1, CLIENTE, LocalDateTime.of(2026, 11, 12, 9, 0))));
    }

    private void conReservas(BookingSlotDto... reservas) {
        lenient().when(bookingDao.getBookingsOnOrOf(any(), anyLong())).thenReturn(List.of(reservas));
    }

    private FacilityMapServiceImpl serviceAt(LocalDateTime instante) {
        ZoneId zona = ZoneId.systemDefault();
        Clock clock = Clock.fixed(instante.atZone(zona).toInstant(), zona);
        return new FacilityMapServiceImpl(facilityDao, eventDao, bookingDao, HORARIO, clock);
    }

    @Test
    void sinFiltrosDevuelveTodasConSuEstadoCursillosYReservas() {
        List<FacilityMapItemDto> mapa = service.getMap(CLIENTE, null, null, false);

        assertEquals(List.of(
                new FacilityMapItemDto(gimnasio, FacilityStatus.OPEN, List.of(spinning), false),
                new FacilityMapItemDto(piscina, FacilityStatus.COURSE, List.of(aquagym, natacion), true),
                new FacilityMapItemDto(padel, FacilityStatus.OPEN, List.of(), true)
        ), mapa);
    }

    @Test
    void pideLosCursillosDelDiaDeHoy() {
        service.getMap(CLIENTE, null, null, false);

        verify(eventDao).getCoursesOn(LocalDate.of(2026, 11, 10));
    }

    @Test
    void instalacionSinCursillosTieneListaVacia() {
        FacilityMapItemDto item = service.getMap(CLIENTE, "PADEL", null, false).get(0);

        assertTrue(item.todayCourses().isEmpty());
    }

    // ---------- Estado ----------

    @Test
    void fueraDelHorarioDelClubTodasEstanCerradas() {
        List<FacilityMapItemDto> mapa = serviceAt(LocalDateTime.of(2026, 11, 10, 23, 0))
                .getMap(CLIENTE, null, null, false);

        assertTrue(mapa.stream().allMatch(i -> i.status() == FacilityStatus.CLOSED));
    }

    @Test
    void elDomingoTodasEstanCerradas() {
        List<FacilityMapItemDto> mapa = serviceAt(LocalDateTime.of(2026, 11, 15, 11, 0))
                .getMap(CLIENTE, null, null, false);

        assertTrue(mapa.stream().allMatch(i -> i.status() == FacilityStatus.CLOSED));
    }

    @Test
    void conElClubCerradoNoCuentaElCursoEnMarcha() {
        // El domingo a las 17:30 el cursillo de natación estaría en marcha, pero el club no abre
        FacilityMapItemDto piscinaDomingo = serviceAt(LocalDateTime.of(2026, 11, 15, 17, 30))
                .getMap(CLIENTE, "POOL", null, false).get(0);

        assertEquals(FacilityStatus.CLOSED, piscinaDomingo.status());
    }

    @Test
    void elCursoSoloCuentaMientrasEstaEnMarcha() {
        assertEquals(FacilityStatus.COURSE, statusOfPiscinaAt(LocalTime.of(10, 0)));
        assertEquals(FacilityStatus.COURSE, statusOfPiscinaAt(LocalTime.of(10, 44)));
        assertEquals(FacilityStatus.OPEN, statusOfPiscinaAt(LocalTime.of(10, 45)));
        assertEquals(FacilityStatus.OPEN, statusOfPiscinaAt(LocalTime.of(9, 59)));
    }

    private FacilityStatus statusOfPiscinaAt(LocalTime hora) {
        return serviceAt(LocalDateTime.of(LocalDate.of(2026, 11, 10), hora))
                .getMap(CLIENTE, "POOL", null, false).get(0).status();
    }

    @Test
    void pideLasReservasDeHoyYLasDelUsuario() {
        service.getMap(CLIENTE, null, null, false);

        verify(bookingDao).getBookingsOnOrOf(LocalDate.of(2026, 11, 10), CLIENTE);
    }

    @Test
    void unaReservaDeOtroSocioEnCursoDejaLaInstalacionReservada() {
        conReservas(new BookingSlotDto(6, 21, LocalDateTime.of(2026, 11, 10, 10, 0)));

        assertEquals(FacilityStatus.RESERVED, service.getMap(CLIENTE, "PADEL", null, false).get(0).status());
    }

    @Test
    void laReservaDeOtroSoloCuentaMientrasDura() {
        conReservas(new BookingSlotDto(6, 21, LocalDateTime.of(2026, 11, 10, 10, 0)));

        assertEquals(FacilityStatus.OPEN, statusOfPadelAt(LocalTime.of(9, 59)));
        assertEquals(FacilityStatus.RESERVED, statusOfPadelAt(LocalTime.of(10, 0)));
        assertEquals(FacilityStatus.RESERVED, statusOfPadelAt(LocalTime.of(10, 59)));
        assertEquals(FacilityStatus.OPEN, statusOfPadelAt(LocalTime.of(11, 0)));
    }

    private FacilityStatus statusOfPadelAt(LocalTime hora) {
        return serviceAt(LocalDateTime.of(LocalDate.of(2026, 11, 10), hora))
                .getMap(CLIENTE, "PADEL", null, false).get(0).status();
    }

    @Test
    void laReservaPropiaEnCursoNoDejaLaInstalacionReservada() {
        conReservas(new BookingSlotDto(6, CLIENTE, LocalDateTime.of(2026, 11, 10, 10, 0)));

        FacilityMapItemDto padelItem = service.getMap(CLIENTE, "PADEL", null, false).get(0);

        assertEquals(FacilityStatus.OPEN, padelItem.status());
        assertTrue(padelItem.hasReservation());
    }

    @Test
    void elCursoTienePrioridadSobreLaReservaDeOtro() {
        // A las 10:15 hay Aquagym en la piscina, aunque otro socio la tenga reservada
        conReservas(new BookingSlotDto(1, 21, LocalDateTime.of(2026, 11, 10, 10, 0)));

        assertEquals(FacilityStatus.COURSE, service.getMap(CLIENTE, "POOL", null, false).get(0).status());
    }

    @Test
    void lasReservasDeOtrosNoCuentanComoMias() {
        conReservas(new BookingSlotDto(6, 21, LocalDateTime.of(2026, 11, 10, 10, 0)));

        assertTrue(service.getMap(CLIENTE, null, null, true).isEmpty());
    }

    // ---------- Filtros ----------

    @Test
    void filtroPorEstadoReservada() {
        conReservas(new BookingSlotDto(6, 21, LocalDateTime.of(2026, 11, 10, 10, 0)));

        assertEquals(List.of(padel), facilities(service.getMap(CLIENTE, null, FacilityStatus.RESERVED, false)));
    }

    @Test
    void filtroPorTipoDevuelveSoloLasDeEseTipo() {
        List<FacilityMapItemDto> mapa = service.getMap(CLIENTE, "POOL", null, false);

        assertEquals(List.of(piscina), facilities(mapa));
    }

    @Test
    void filtroPorTipoSinInstalacionesDeEseTipoDevuelveVacio() {
        assertTrue(service.getMap(CLIENTE, "OTHER", null, false).isEmpty());
    }

    @Test
    void filtroPorEstadoDevuelveSoloLasDeEseEstado() {
        assertEquals(List.of(piscina), facilities(service.getMap(CLIENTE, null, FacilityStatus.COURSE, false)));
        assertEquals(List.of(gimnasio, padel), facilities(service.getMap(CLIENTE, null, FacilityStatus.OPEN, false)));
        assertTrue(service.getMap(CLIENTE, null, FacilityStatus.CLOSED, false).isEmpty());
    }

    @Test
    void filtroSoloReservadasDevuelveLasInstalacionesConReserva() {
        List<FacilityMapItemDto> mapa = service.getMap(CLIENTE, null, null, true);

        assertEquals(List.of(piscina, padel), facilities(mapa));
        assertTrue(mapa.stream().allMatch(FacilityMapItemDto::hasReservation));
    }

    @Test
    void losTresFiltrosSeCombinan() {
        assertEquals(List.of(padel), facilities(service.getMap(CLIENTE, "PADEL", FacilityStatus.OPEN, true)));
        assertEquals(List.of(piscina), facilities(service.getMap(CLIENTE, null, FacilityStatus.COURSE, true)));
        assertTrue(service.getMap(CLIENTE, "PADEL", FacilityStatus.COURSE, true).isEmpty());
        assertTrue(service.getMap(CLIENTE, "GYM", FacilityStatus.OPEN, true).isEmpty());
    }

    @Test
    void usuarioSinReservasNoTieneNingunaMarcada() {
        List<FacilityMapItemDto> mapa = service.getMap(99, null, null, false);

        assertEquals(3, mapa.size());
        assertFalse(mapa.stream().anyMatch(FacilityMapItemDto::hasReservation));
    }

    @Test
    void usuarioSinReservasConFiltroSoloReservadasDevuelveVacio() {
        assertTrue(service.getMap(99, null, null, true).isEmpty());
    }

    private static List<FacilityMapDto> facilities(List<FacilityMapItemDto> mapa) {
        return mapa.stream().map(FacilityMapItemDto::facility).toList();
    }
}
