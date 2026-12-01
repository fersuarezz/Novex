package giis.ips.service.facility;

import java.util.stream.Collectors;
import java.util.Map;
import giis.ips.service.repair.RepairOrderDao;
import giis.ips.domain.model.repair.RepairOrderDto;
import giis.ips.config.ClubHours;
import giis.ips.domain.model.booking.BookingSlotDto;
import giis.ips.domain.model.course.Course;
import giis.ips.domain.model.course.CourseSchedule;
import giis.ips.domain.model.facility.BookType;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.facility.map.BookedSlot;
import giis.ips.domain.model.facility.map.FacilityMapDto;
import giis.ips.domain.model.facility.map.FacilityMapItemDto;
import giis.ips.domain.model.facility.map.FacilityStatus;
import giis.ips.service.booking.BookingDao;
import giis.ips.service.course.CourseDao;
import giis.ips.service.rental.RentalDao;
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

import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class FacilityMapServiceImplTest {
    private static final FacilityTypeDto POOL = new FacilityTypeDto("POOL", BookType.INDIVIDUAL);
    private static final FacilityTypeDto GYM = new FacilityTypeDto("GYM", BookType.INDIVIDUAL);
    private static final FacilityTypeDto PADEL = new FacilityTypeDto("PADEL", BookType.COLLECTIVE);

    private static final Set<DayOfWeek> LUNES_A_SABADO = EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.SATURDAY);

    private static final ClubHours HORARIO = new ClubHours(LocalTime.of(8, 0), LocalTime.of(22, 0));

    /** Martes 10 de noviembre a las 10:15: el Aquagym (10:00-10:45) está en marcha en la piscina. */
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 10, 10, 15);
    private static final long CLIENTE = 20;
    private static final int CAPACIDAD = 4;

    @Mock
    private FacilityDao facilityDao;

    @Mock
    private CourseDao courseDao;

    @Mock
    private BookingDao bookingDao;

    @Mock
    private RepairOrderDao repairOrderDao;

    @Mock
    private RentalDao rentalDao;

    private FacilityMapServiceImpl service;

    private final FacilityMapDto piscina = new FacilityMapDto(1, "Piscina Centro", POOL, 43.531576, -5.638463, null, CAPACIDAD);
    private final FacilityMapDto gimnasio = new FacilityMapDto(5, "Gimnasio", GYM, 43.531263, -5.642769, null, CAPACIDAD);
    private final FacilityMapDto padel = new FacilityMapDto(6, "Pistas de Padel", PADEL, 43.533104, -5.638934, null, CAPACIDAD);

    private final Course aquagym = new Course(2, "Aquagym", new CourseSchedule(
            LocalDate.of(2026, 11, 10), LocalDate.of(2026, 11, 10), LocalTime.of(10, 0), 45, LUNES_A_SABADO), 10, 1, null);
    private final Course natacion = new Course(1, "Cursillo de natacion", new CourseSchedule(
            LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 30), LocalTime.of(17, 0), 60, LUNES_A_SABADO), 10, 1, null);
    private final Course spinning = new Course(3, "Spinning", new CourseSchedule(
            LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 27), LocalTime.of(19, 0), 60, LUNES_A_SABADO), 10, 5, null);

    @BeforeEach
    void setUp() {
        service = serviceAt(AHORA);

        lenient().when(facilityDao.getFacilitiesForMap()).thenReturn(List.of(gimnasio, piscina, padel));
        lenient().when(courseDao.findOn(any())).thenReturn(List.of(aquagym, natacion, spinning));
        // Al cliente le quedan reservas hoy en la piscina y el pádel, pero ahora no están en marcha
        lenient().when(bookingDao.getBookingsOn(any())).thenReturn(List.of(
                new BookingSlotDto(1, CLIENTE, LocalDateTime.of(2026, 11, 10, 12, 0), 1, "Socio Prueba"),
                new BookingSlotDto(6, CLIENTE, LocalDateTime.of(2026, 11, 10, 18, 0), 1, "Socio Prueba")));
    }

    private void conReservas(BookingSlotDto... reservas) {
        lenient().when(bookingDao.getBookingsOn(any())).thenReturn(List.of(reservas));
    }

    private FacilityMapServiceImpl serviceAt(LocalDateTime instante) {
        ZoneId zona = ZoneId.systemDefault();
        Clock clock = Clock.fixed(instante.atZone(zona).toInstant(), zona);
        return new FacilityMapServiceImpl(facilityDao, courseDao, bookingDao, repairOrderDao, rentalDao, HORARIO, clock);
    }

    @Test
    void sinFiltrosDevuelveTodasConSuEstadoCursillosYReservas() {
        List<FacilityMapItemDto> mapa = service.getMap(CLIENTE, null, null, false, false);

        assertEquals(List.of(
                new FacilityMapItemDto(gimnasio, FacilityStatus.OPEN, List.of(spinning), List.of(), false),
                new FacilityMapItemDto(piscina, FacilityStatus.COURSE, List.of(aquagym, natacion),
                        List.of(new BookedSlot(LocalTime.of(12, 0), LocalTime.of(13, 0), false, true, false, 1, List.of())), true),
                new FacilityMapItemDto(padel, FacilityStatus.OPEN, List.of(),
                        List.of(new BookedSlot(LocalTime.of(18, 0), LocalTime.of(19, 0), false, true, true, 1, List.of())), true)
        ), mapa);
    }

    @Test
    void pideLosCursillosDelDiaDeHoy() {
        service.getMap(CLIENTE, null, null, false, false);

        verify(courseDao).findOn(LocalDate.of(2026, 11, 10));
    }

    @Test
    void instalacionSinCursillosTieneListaVacia() {
        FacilityMapItemDto item = service.getMap(CLIENTE, "PADEL", null, false, false).get(0);

        assertTrue(item.todayCourses().isEmpty());
    }

    // ---------- Estado ----------

    @Test
    void unaInstalacionConUnaOrdenDeReparacionEnCursoSaleEnReparacionAunqueTengaCursillo() {
        when(repairOrderDao.findBlockingBetween(anyLong(), eq(AHORA), eq(AHORA.plusSeconds(1)))).thenAnswer(
                llamada -> llamada.<Long>getArgument(0) == 1L
                        ? List.of(new RepairOrderDto(7L, 3L, 1L, 21L, "Cambiar el filtro", 2, AHORA.minusHours(1),
                        AHORA.minusHours(1), AHORA.plusHours(1), null, null))
                        : List.of());

        Map<Long, FacilityStatus> estados = service.getMap(CLIENTE, null, null, false, false).stream()
                .collect(Collectors.toMap(item -> item.facility().id(), FacilityMapItemDto::status));

        assertEquals(FacilityStatus.REPAIR, estados.get(1L));
        assertEquals(FacilityStatus.OPEN, estados.get(5L));
    }

    @Test
    void unaInstalacionAlquiladaHoySaleAlquiladaAunqueTengaCursillo() {
        when(rentalDao.existsActiveOn(anyLong(), eq(AHORA.toLocalDate())))
                .thenAnswer(llamada -> llamada.<Long>getArgument(0) == 1L);

        Map<Long, FacilityStatus> estados = service.getMap(CLIENTE, null, null, false, false).stream()
                .collect(Collectors.toMap(item -> item.facility().id(), FacilityMapItemDto::status));

        assertEquals(FacilityStatus.RENTED, estados.get(1L));
        assertEquals(FacilityStatus.OPEN, estados.get(5L));
    }

    @Test
    void unaInstalacionAlquiladaEnReparacionSaleEnReparacion() {
        lenient().when(rentalDao.existsActiveOn(anyLong(), any())).thenReturn(true);
        when(repairOrderDao.findBlockingBetween(anyLong(), eq(AHORA), eq(AHORA.plusSeconds(1)))).thenReturn(
                List.of(new RepairOrderDto(7L, 3L, 6L, 21L, "Cambiar la red", 2, AHORA.minusHours(1),
                        AHORA.minusHours(1), AHORA.plusHours(1), null, null)));

        assertEquals(FacilityStatus.REPAIR, service.getMap(CLIENTE, "PADEL", null, false, false).get(0).status());
    }

    @Test
    void conElClubCerradoUnaInstalacionAlquiladaSaleCerrada() {
        lenient().when(rentalDao.existsActiveOn(anyLong(), any())).thenReturn(true);

        List<FacilityMapItemDto> mapa = serviceAt(LocalDateTime.of(2026, 11, 10, 23, 0))
                .getMap(CLIENTE, null, null, false, false);

        assertTrue(mapa.stream().allMatch(i -> i.status() == FacilityStatus.CLOSED));
    }

    @Test
    void fueraDelHorarioDelClubTodasEstanCerradas() {
        List<FacilityMapItemDto> mapa = serviceAt(LocalDateTime.of(2026, 11, 10, 23, 0))
                .getMap(CLIENTE, null, null, false, false);

        assertTrue(mapa.stream().allMatch(i -> i.status() == FacilityStatus.CLOSED));
    }

    @Test
    void elDomingoTodasEstanCerradas() {
        List<FacilityMapItemDto> mapa = serviceAt(LocalDateTime.of(2026, 11, 15, 11, 0))
                .getMap(CLIENTE, null, null, false, false);

        assertTrue(mapa.stream().allMatch(i -> i.status() == FacilityStatus.CLOSED));
    }

    @Test
    void conElClubCerradoNoCuentaElCursoEnMarcha() {
        // El domingo a las 17:30 el cursillo de natación estaría en marcha, pero el club no abre
        FacilityMapItemDto piscinaDomingo = serviceAt(LocalDateTime.of(2026, 11, 15, 17, 30))
                .getMap(CLIENTE, "POOL", null, false, false).get(0);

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
                .getMap(CLIENTE, "POOL", null, false, false).get(0).status();
    }

    @Test
    void pideLasReservasDeHoy() {
        service.getMap(CLIENTE, null, null, false, false);

        verify(bookingDao).getBookingsOn(LocalDate.of(2026, 11, 10));
    }

    @Test
    void unaReservaDeOtroSocioEnCursoDejaLaInstalacionReservada() {
        conReservas(new BookingSlotDto(6, 21, LocalDateTime.of(2026, 11, 10, 10, 0), 1, "Socio Prueba"));

        assertEquals(FacilityStatus.RESERVED, service.getMap(CLIENTE, "PADEL", null, false, false).get(0).status());
    }

    @Test
    void laReservaDeOtroSoloCuentaMientrasDura() {
        conReservas(new BookingSlotDto(6, 21, LocalDateTime.of(2026, 11, 10, 10, 0), 1, "Socio Prueba"));

        assertEquals(FacilityStatus.OPEN, statusOfPadelAt(LocalTime.of(9, 59)));
        assertEquals(FacilityStatus.RESERVED, statusOfPadelAt(LocalTime.of(10, 0)));
        assertEquals(FacilityStatus.RESERVED, statusOfPadelAt(LocalTime.of(10, 59)));
        assertEquals(FacilityStatus.OPEN, statusOfPadelAt(LocalTime.of(11, 0)));
    }

    private FacilityStatus statusOfPadelAt(LocalTime hora) {
        return serviceAt(LocalDateTime.of(LocalDate.of(2026, 11, 10), hora))
                .getMap(CLIENTE, "PADEL", null, false, false).get(0).status();
    }

    @Test
    void laReservaPropiaEnCursoDejaLaInstalacionComoMia() {
        conReservas(new BookingSlotDto(6, CLIENTE, LocalDateTime.of(2026, 11, 10, 10, 0), 1, "Socio Prueba"));

        FacilityMapItemDto padelItem = service.getMap(CLIENTE, "PADEL", null, false, false).get(0);

        assertEquals(FacilityStatus.MINE, padelItem.status());
        assertTrue(padelItem.hasReservation());
    }

    @Test
    void laReservaPropiaSoloEsMiaMientrasDura() {
        conReservas(new BookingSlotDto(6, CLIENTE, LocalDateTime.of(2026, 11, 10, 10, 0), 1, "Socio Prueba"));

        assertEquals(FacilityStatus.OPEN, statusOfPadelAt(LocalTime.of(9, 59)));
        assertEquals(FacilityStatus.MINE, statusOfPadelAt(LocalTime.of(10, 0)));
        assertEquals(FacilityStatus.MINE, statusOfPadelAt(LocalTime.of(10, 59)));
        assertEquals(FacilityStatus.OPEN, statusOfPadelAt(LocalTime.of(11, 0)));
    }

    @Test
    void laReservaPropiaFuturaNoCambiaElEstadoPeroCuentaComoReserva() {
        FacilityMapItemDto padelItem = service.getMap(CLIENTE, "PADEL", null, false, false).get(0);

        assertEquals(FacilityStatus.OPEN, padelItem.status());
        assertTrue(padelItem.hasReservation());
    }

    @Test
    void laReservaPropiaYaTerminadaNoCuenta() {
        // A las 10:15 la reserva de las 9:00 ya terminó
        conReservas(new BookingSlotDto(6, CLIENTE, LocalDateTime.of(2026, 11, 10, 9, 0), 1, "Socio Prueba"));

        FacilityMapItemDto padelItem = service.getMap(CLIENTE, "PADEL", null, false, false).get(0);

        assertEquals(FacilityStatus.OPEN, padelItem.status());
        assertFalse(padelItem.hasReservation());
    }

    @Test
    void elCursoTienePrioridadSobreLaReservaPropia() {
        conReservas(new BookingSlotDto(1, CLIENTE, LocalDateTime.of(2026, 11, 10, 10, 0), 1, "Socio Prueba"));

        assertEquals(FacilityStatus.COURSE, service.getMap(CLIENTE, "POOL", null, false, false).get(0).status());
    }

    @Test
    void muestraSoloLasReservasDeHoyQueNoHanTerminado() {
        // A las 10:15: la de las 9:00 ya terminó, la de las 10:00 está en marcha y la de las 18:00 está por llegar
        conReservas(
                new BookingSlotDto(6, 21, LocalDateTime.of(2026, 11, 10, 9, 0), 1, "Socio Prueba"),
                new BookingSlotDto(6, 21, LocalDateTime.of(2026, 11, 10, 10, 0), 1, "Socio Prueba"),
                new BookingSlotDto(6, 22, LocalDateTime.of(2026, 11, 10, 18, 0), 1, "Socio Prueba"));

        assertEquals(List.of(
                new BookedSlot(LocalTime.of(10, 0), LocalTime.of(11, 0), true, false, true, 1, List.of()),
                new BookedSlot(LocalTime.of(18, 0), LocalTime.of(19, 0), false, false, true, 1, List.of())
        ), service.getMap(CLIENTE, "PADEL", null, false, false).get(0).bookingsToday());
    }

    @Test
    void unaReservaDeDosHorasCuentaHastaQueTermina() {
        conReservas(new BookingSlotDto(6, 21, LocalDateTime.of(2026, 11, 10, 10, 0), 2, "Socio Prueba"));

        assertEquals(FacilityStatus.RESERVED, statusOfPadelAt(LocalTime.of(11, 59)));
        assertEquals(FacilityStatus.OPEN, statusOfPadelAt(LocalTime.of(12, 0)));
        assertEquals(List.of(new BookedSlot(LocalTime.of(10, 0), LocalTime.of(12, 0), true, false, true, 1, List.of())),
                service.getMap(CLIENTE, "PADEL", null, false, false).get(0).bookingsToday());
    }

    @Test
    void filtroDeMisReservasDevuelveSoloDondeTengoReservasQueNoHanTerminado() {
        // A las 10:15: en la piscina ya terminó, en el pádel está por llegar
        conReservas(
                new BookingSlotDto(1, CLIENTE, LocalDateTime.of(2026, 11, 10, 9, 0), 1, "Socio Prueba"),
                new BookingSlotDto(6, CLIENTE, LocalDateTime.of(2026, 11, 10, 18, 0), 1, "Socio Prueba"));

        assertEquals(List.of(padel), facilities(service.getMap(CLIENTE, null, null, true, false)));
    }

    @Test
    void filtroDeMisReservasSeCombinaConTipoYEstado() {
        conReservas(new BookingSlotDto(6, CLIENTE, LocalDateTime.of(2026, 11, 10, 18, 0), 1, "Socio Prueba"));

        assertEquals(List.of(padel), facilities(service.getMap(CLIENTE, "PADEL", FacilityStatus.OPEN, true, false)));
        assertTrue(service.getMap(CLIENTE, "POOL", null, true, false).isEmpty());
        assertTrue(service.getMap(CLIENTE, "PADEL", FacilityStatus.RESERVED, true, false).isEmpty());
    }

    @Test
    void elNombreDelSocioSoloSeIndicaSiSePideYNoEsLaReservaPropia() {
        conReservas(
                new BookingSlotDto(6, CLIENTE, LocalDateTime.of(2026, 11, 10, 18, 0), 1, "Yo Mismo"),
                new BookingSlotDto(6, 21, LocalDateTime.of(2026, 11, 10, 20, 0), 1, "Otra Socia"));

        assertEquals(List.of(
                new BookedSlot(LocalTime.of(18, 0), LocalTime.of(19, 0), false, true, true, 1, List.of()),
                new BookedSlot(LocalTime.of(20, 0), LocalTime.of(21, 0), false, false, true, 1, List.of("Otra Socia"))
        ), service.getMap(CLIENTE, "PADEL", null, false, true).get(0).bookingsToday());
        assertTrue(service.getMap(CLIENTE, "PADEL", null, false, false).get(0).bookingsToday().stream()
                .allMatch(reserva -> reserva.clientNames().isEmpty()));
    }

    @Test
    void lasReservasPropiasDeHoySalenMarcadasComoMias() {
        conReservas(
                new BookingSlotDto(6, CLIENTE, LocalDateTime.of(2026, 11, 10, 18, 0), 1, "Socio Prueba"),
                new BookingSlotDto(6, 21, LocalDateTime.of(2026, 11, 10, 20, 0), 1, "Socio Prueba"));

        assertEquals(List.of(
                new BookedSlot(LocalTime.of(18, 0), LocalTime.of(19, 0), false, true, true, 1, List.of()),
                new BookedSlot(LocalTime.of(20, 0), LocalTime.of(21, 0), false, false, true, 1, List.of())
        ), service.getMap(CLIENTE, "PADEL", null, false, false).get(0).bookingsToday());
    }

    // ---------- Una fila por franja ----------

    @Test
    void unaReservaEnGrupoSaleUnaSolaVez() {
        // Cada miembro del grupo tiene su reserva, con su bono
        conReservas(
                new BookingSlotDto(6, 21, LocalDateTime.of(2026, 11, 10, 18, 0), 1, "Ana Uno"),
                new BookingSlotDto(6, 22, LocalDateTime.of(2026, 11, 10, 18, 0), 1, "Bea Dos"),
                new BookingSlotDto(6, 23, LocalDateTime.of(2026, 11, 10, 18, 0), 1, "Carla Tres"));

        assertEquals(List.of(new BookedSlot(LocalTime.of(18, 0), LocalTime.of(19, 0), false, false, true, 3,
                        List.of("Ana Uno", "Bea Dos", "Carla Tres"))),
                service.getMap(CLIENTE, "PADEL", null, false, true).get(0).bookingsToday());
    }

    @Test
    void lasReservasIndividualesDeLaMismaHoraSalenJuntasConCuantasHay() {
        conReservas(
                new BookingSlotDto(5, 21, LocalDateTime.of(2026, 11, 10, 18, 0), 1, "Ana Uno"),
                new BookingSlotDto(5, 22, LocalDateTime.of(2026, 11, 10, 18, 0), 1, "Bea Dos"),
                new BookingSlotDto(5, 23, LocalDateTime.of(2026, 11, 10, 18, 0), 2, "Carla Tres"),
                new BookingSlotDto(5, 24, LocalDateTime.of(2026, 11, 10, 20, 0), 1, "Dora Cuatro"));

        assertEquals(List.of(
                new BookedSlot(LocalTime.of(18, 0), LocalTime.of(19, 0), false, false, false, 2, List.of()),
                new BookedSlot(LocalTime.of(18, 0), LocalTime.of(20, 0), false, false, false, 1, List.of()),
                new BookedSlot(LocalTime.of(20, 0), LocalTime.of(21, 0), false, false, false, 1, List.of())
        ), service.getMap(CLIENTE, "GYM", null, false, false).get(0).bookingsToday());
    }

    @Test
    void laFranjaEnLaQueEstoyEsMiaYNoMeNombra() {
        conReservas(
                new BookingSlotDto(6, 21, LocalDateTime.of(2026, 11, 10, 10, 0), 1, "Ana Uno"),
                new BookingSlotDto(6, CLIENTE, LocalDateTime.of(2026, 11, 10, 10, 0), 1, "Yo Mismo"));

        FacilityMapItemDto padelItem = service.getMap(CLIENTE, "PADEL", null, false, true).get(0);

        assertEquals(FacilityStatus.MINE, padelItem.status());
        assertTrue(padelItem.hasReservation());
        assertEquals(List.of(new BookedSlot(LocalTime.of(10, 0), LocalTime.of(11, 0), true, true, true, 2,
                List.of("Ana Uno"))), padelItem.bookingsToday());
    }

    @Test
    void unGrupoDeOtrosDejaLaInstalacionReservada() {
        conReservas(
                new BookingSlotDto(6, 21, LocalDateTime.of(2026, 11, 10, 10, 0), 1, "Ana Uno"),
                new BookingSlotDto(6, 22, LocalDateTime.of(2026, 11, 10, 10, 0), 1, "Bea Dos"));

        FacilityMapItemDto padelItem = service.getMap(CLIENTE, "PADEL", null, false, false).get(0);

        assertEquals(FacilityStatus.RESERVED, padelItem.status());
        assertFalse(padelItem.hasReservation());
    }

    @Test
    void soloSeVenLosDosPrimerosNombresYCuantosMasHay() {
        BookedSlot franja = new BookedSlot(LocalTime.of(10, 0), LocalTime.of(11, 0), false, false, false, 4,
                List.of("Ana Uno", "Bea Dos", "Carla Tres", "Dora Cuatro"));

        assertEquals(List.of("Ana Uno", "Bea Dos"), franja.shownNames());
        assertEquals(2, franja.hiddenNames());
    }

    @Test
    void elCursoTienePrioridadSobreLaReservaDeOtro() {
        // A las 10:15 hay Aquagym en la piscina, aunque otro socio la tenga reservada
        conReservas(new BookingSlotDto(1, 21, LocalDateTime.of(2026, 11, 10, 10, 0), 1, "Socio Prueba"));

        assertEquals(FacilityStatus.COURSE, service.getMap(CLIENTE, "POOL", null, false, false).get(0).status());
    }

    @Test
    void lasReservasDeOtrosNoCuentanComoMias() {
        conReservas(new BookingSlotDto(6, 21, LocalDateTime.of(2026, 11, 10, 10, 0), 1, "Socio Prueba"));

        assertFalse(service.getMap(CLIENTE, "PADEL", null, false, false).get(0).hasReservation());
    }

    // ---------- Filtros ----------

    @Test
    void filtroPorEstadoReservada() {
        conReservas(new BookingSlotDto(6, 21, LocalDateTime.of(2026, 11, 10, 10, 0), 1, "Socio Prueba"));

        assertEquals(List.of(padel), facilities(service.getMap(CLIENTE, null, FacilityStatus.RESERVED, false, false)));
    }

    @Test
    void filtroPorEstadoMia() {
        conReservas(new BookingSlotDto(6, CLIENTE, LocalDateTime.of(2026, 11, 10, 10, 0), 1, "Socio Prueba"));

        assertEquals(List.of(padel), facilities(service.getMap(CLIENTE, null, FacilityStatus.MINE, false, false)));
    }

    @Test
    void filtroPorTipoDevuelveSoloLasDeEseTipo() {
        List<FacilityMapItemDto> mapa = service.getMap(CLIENTE, "POOL", null, false, false);

        assertEquals(List.of(piscina), facilities(mapa));
    }

    @Test
    void filtroPorTipoSinInstalacionesDeEseTipoDevuelveVacio() {
        assertTrue(service.getMap(CLIENTE, "OTHER", null, false, false).isEmpty());
    }

    @Test
    void filtroPorEstadoDevuelveSoloLasDeEseEstado() {
        assertEquals(List.of(piscina), facilities(service.getMap(CLIENTE, null, FacilityStatus.COURSE, false, false)));
        assertEquals(List.of(gimnasio, padel), facilities(service.getMap(CLIENTE, null, FacilityStatus.OPEN, false, false)));
        assertTrue(service.getMap(CLIENTE, null, FacilityStatus.CLOSED, false, false).isEmpty());
    }

    @Test
    void losDosFiltrosSeCombinan() {
        assertEquals(List.of(padel), facilities(service.getMap(CLIENTE, "PADEL", FacilityStatus.OPEN, false, false)));
        assertEquals(List.of(piscina), facilities(service.getMap(CLIENTE, "POOL", FacilityStatus.COURSE, false, false)));
        assertTrue(service.getMap(CLIENTE, "PADEL", FacilityStatus.COURSE, false, false).isEmpty());
    }

    @Test
    void usuarioSinReservasNoTieneNingunaMarcada() {
        List<FacilityMapItemDto> mapa = service.getMap(99, null, null, false, false);

        assertEquals(3, mapa.size());
        assertFalse(mapa.stream().anyMatch(FacilityMapItemDto::hasReservation));
    }

    private static List<FacilityMapDto> facilities(List<FacilityMapItemDto> mapa) {
        return mapa.stream().map(FacilityMapItemDto::facility).toList();
    }
}
