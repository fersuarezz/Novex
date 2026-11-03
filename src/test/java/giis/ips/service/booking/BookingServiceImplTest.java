package giis.ips.service.booking;

import giis.ips.config.ClubHours;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.BookingMembersException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.booking.ActiveBooking;
import giis.ips.domain.model.booking.AvailableSlotDto;
import giis.ips.domain.model.booking.CancelledBookingDto;
import giis.ips.domain.model.booking.MemberProblem;
import giis.ips.domain.model.booking.NewBookingDto;
import giis.ips.domain.model.booking.PartnerDto;
import giis.ips.domain.model.course.Course;
import giis.ips.domain.model.course.CourseSchedule;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.facility.TypeUsage;
import giis.ips.service.client.ClientDao;
import giis.ips.service.course.CourseDao;
import giis.ips.service.facility.FacilityDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingServiceImplTest {

    // Lunes 2 de noviembre de 2026 a las 10:00
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 2, 10, 0);
    private static final Clock RELOJ = Clock.fixed(AHORA.atZone(ZoneId.systemDefault()).toInstant(),
            ZoneId.systemDefault());
    private static final LocalDate MANANA = AHORA.toLocalDate().plusDays(1);
    private static final LocalDateTime INICIO = MANANA.atTime(18, 0);

    private static final long GIMNASIO_ID = 5L;
    private static final long PADEL_ID = 6L;
    private static final long SOCIO_ID = 20L;
    private static final long COMPANERO_ID = 21L;
    private static final long CURSO_ID = 30L;

    private static final FacilityDto GIMNASIO = new FacilityDto(GIMNASIO_ID, "Gimnasio",
            new FacilityTypeDto("GYM", TypeUsage.INDIVIDUAL), 2, null);
    private static final FacilityDto PADEL = new FacilityDto(PADEL_ID, "Pádel",
            new FacilityTypeDto("PADEL", TypeUsage.COLLECTIVE), 4, null, 2);
    private static final String COMPANERO_NIF = "21212121A";
    private static final PartnerDto COMPANERO = new PartnerDto(COMPANERO_ID, COMPANERO_NIF, "Beatriz León");

    @Mock
    private BookingDao bookingDao;

    @Mock
    private FacilityDao facilityDao;

    @Mock
    private CourseDao courseDao;

    @Mock
    private ClientDao clientDao;

    private BookingServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new BookingServiceImpl(bookingDao, facilityDao, courseDao, clientDao,
                new ClubHours(LocalTime.of(8, 0), LocalTime.of(22, 0)), RELOJ);
    }

    // --- Reserva individual ---

    @Test
    void reservaIndividualGastaUnBonoDelSocio() throws ApplicationException {
        stubInstalacion(GIMNASIO);
        stubSocioActivo();
        stubSinCursos(GIMNASIO_ID);
        stubReservasDeLaInstalacion(GIMNASIO_ID);
        stubBono(SOCIO_ID, "GYM", 50L);
        stubSinReservasCercanas(SOCIO_ID, GIMNASIO_ID);
        when(bookingDao.insert(50L, GIMNASIO_ID, INICIO, SOCIO_ID)).thenReturn(9L);

        assertEquals(9L, service.book(SOCIO_ID, new NewBookingDto(GIMNASIO_ID, INICIO, List.of())));
        verify(bookingDao).lockFacility(GIMNASIO_ID);
    }

    @Test
    void sinBonoNoSePuedeReservar() {
        stubInstalacion(GIMNASIO);
        stubSocioActivo();
        stubSinCursos(GIMNASIO_ID);
        stubReservasDeLaInstalacion(GIMNASIO_ID);
        when(bookingDao.findUnusedPass(SOCIO_ID, "GYM")).thenReturn(Optional.empty());

        assertEquals(List.of(new MemberProblem(null, "noPass", List.of("Gimnasio"))),
                assertProblems(() -> service.book(SOCIO_ID, new NewBookingDto(GIMNASIO_ID, INICIO, List.of()))));
        verifyNoInsert();
    }

    @Test
    void noSePuedeReservarLaMismaInstalacionAntesDe24Horas() {
        stubInstalacion(GIMNASIO);
        stubSocioActivo();
        stubSinCursos(GIMNASIO_ID);
        stubReservasDeLaInstalacion(GIMNASIO_ID);
        stubBono(SOCIO_ID, "GYM", 50L);
        when(bookingDao.findActiveOfClientStrictlyBetween(SOCIO_ID, GIMNASIO_ID, INICIO.minusHours(24),
                INICIO.plusHours(24)))
                .thenReturn(List.of(new ActiveBooking(3L, SOCIO_ID, "Socio " + SOCIO_ID, GIMNASIO_ID, INICIO.minusHours(23))));

        assertEquals(List.of(new MemberProblem(null, "tooSoon", List.of("Gimnasio", "02-11-2026", LocalTime.of(19, 0)))),
                assertProblems(() -> service.book(SOCIO_ID, new NewBookingDto(GIMNASIO_ID, INICIO, List.of()))));
        verifyNoInsert();
    }

    @Test
    void variasReservasIndividualesCompartenLaFranjaMientrasQuedeAforo() throws ApplicationException {
        stubInstalacion(GIMNASIO);
        stubSocioActivo();
        stubSinCursos(GIMNASIO_ID);
        stubReservasDeLaInstalacion(GIMNASIO_ID, new ActiveBooking(1L, 30L, "Socio " + 30L, GIMNASIO_ID, INICIO));
        stubBono(SOCIO_ID, "GYM", 50L);
        stubSinReservasCercanas(SOCIO_ID, GIMNASIO_ID);
        when(bookingDao.insert(50L, GIMNASIO_ID, INICIO, SOCIO_ID)).thenReturn(9L);

        assertEquals(9L, service.book(SOCIO_ID, new NewBookingDto(GIMNASIO_ID, INICIO, List.of())));
    }

    @Test
    void conElAforoCompletoNoSePuedeReservarIndividualmente() {
        stubInstalacion(GIMNASIO);
        stubSocioActivo();
        stubSinCursos(GIMNASIO_ID);
        stubReservasDeLaInstalacion(GIMNASIO_ID,
                new ActiveBooking(1L, 30L, "Socio " + 30L, GIMNASIO_ID, INICIO),
                new ActiveBooking(2L, 31L, "Socio " + 31L, GIMNASIO_ID, INICIO));

        assertEquals(List.of(2), List.of(assertError("booking.slotFull",
                () -> service.book(SOCIO_ID, new NewBookingDto(GIMNASIO_ID, INICIO, List.of()))).getArgs()));
        verifyNoInsert();
    }

    @Test
    void unaReservaQueAcabaJustoAlEmpezarNoOcupaLaFranja() throws ApplicationException {
        stubInstalacion(GIMNASIO);
        stubSocioActivo();
        stubSinCursos(GIMNASIO_ID);
        stubReservasDeLaInstalacion(GIMNASIO_ID,
                new ActiveBooking(1L, 30L, "Socio " + 30L, GIMNASIO_ID, INICIO.minusHours(1)));
        stubBono(SOCIO_ID, "GYM", 50L);
        stubSinReservasCercanas(SOCIO_ID, GIMNASIO_ID);

        service.book(SOCIO_ID, new NewBookingDto(GIMNASIO_ID, INICIO, List.of()));

        verify(bookingDao).insert(50L, GIMNASIO_ID, INICIO, SOCIO_ID);
    }

    @Test
    void noSePuedeReservarUnaFranjaConCurso() {
        stubInstalacion(GIMNASIO);
        stubSocioActivo();
        when(courseDao.findByFacilityBetween(GIMNASIO_ID, MANANA, MANANA))
                .thenReturn(List.of(curso(GIMNASIO_ID, LocalTime.of(17, 30), 60)));

        assertError("booking.courseClash",
                () -> service.book(SOCIO_ID, new NewBookingDto(GIMNASIO_ID, INICIO, List.of())));
        verifyNoInsert();
    }

    @Test
    void enUnaInstalacionIndividualNoSePuedeReservarConOtros() {
        stubInstalacion(GIMNASIO);

        assertError("booking.individualOnly",
                () -> service.book(SOCIO_ID, new NewBookingDto(GIMNASIO_ID, INICIO, List.of(COMPANERO_NIF))));
        verify(bookingDao, never()).lockFacility(anyLong());
    }

    // --- Franja ---

    @Test
    void laReservaDebeEmpezarEnPunto() {
        stubInstalacion(GIMNASIO);

        assertError("booking.notOnTheHour", () -> service.book(SOCIO_ID,
                new NewBookingDto(GIMNASIO_ID, INICIO.plusMinutes(30), List.of())));
    }

    @Test
    void noSePuedeReservarUnaHoraPasada() {
        stubInstalacion(GIMNASIO);

        assertError("booking.pastStart", () -> service.book(SOCIO_ID,
                new NewBookingDto(GIMNASIO_ID, AHORA.minusHours(1), List.of())));
    }

    @Test
    void laReservaDebeTerminarAntesDelCierre() {
        stubInstalacion(GIMNASIO);

        assertError("booking.outsideClubHours", () -> service.book(SOCIO_ID,
                new NewBookingDto(GIMNASIO_ID, MANANA.atTime(22, 0), List.of())));
    }

    @Test
    void elDomingoNoSePuedeReservar() {
        stubInstalacion(GIMNASIO);

        assertError("booking.outsideClubHours", () -> service.book(SOCIO_ID,
                new NewBookingDto(GIMNASIO_ID, LocalDate.of(2026, 11, 8).atTime(10, 0), List.of())));
    }

    // --- Reserva en grupo ---

    @Test
    void reservaEnGrupoGastaUnBonoDeCadaMiembro() throws ApplicationException {
        stubInstalacion(PADEL);
        stubSocioActivo();
        stubCompaneros(COMPANERO);
        stubSinCursos(PADEL_ID);
        stubReservasDeLaInstalacion(PADEL_ID);
        stubBono(SOCIO_ID, "PADEL", 50L);
        stubBono(COMPANERO_ID, "PADEL", 51L);
        stubSinReservasCercanas(SOCIO_ID, PADEL_ID);
        stubSinReservasCercanas(COMPANERO_ID, PADEL_ID);
        when(bookingDao.insert(50L, PADEL_ID, INICIO, SOCIO_ID)).thenReturn(9L);
        when(bookingDao.insert(51L, PADEL_ID, INICIO, SOCIO_ID)).thenReturn(10L);

        assertEquals(9L, service.book(SOCIO_ID, new NewBookingDto(PADEL_ID, INICIO, List.of(COMPANERO_NIF))));
    }

    @Test
    void siVariosMiembrosNoCumplenSeDevuelvenTodosLosFallosYNadieReserva() {
        PartnerDto otro = new PartnerDto(22L, "22222222B", "Carlos Gil");
        stubInstalacion(PADEL);
        stubSocioActivo();
        stubCompaneros(COMPANERO, otro);
        stubSinCursos(PADEL_ID);
        stubReservasDeLaInstalacion(PADEL_ID);
        when(bookingDao.findUnusedPass(SOCIO_ID, "PADEL")).thenReturn(Optional.empty());
        stubSinReservasCercanas(SOCIO_ID, PADEL_ID);
        when(bookingDao.findUnusedPass(COMPANERO_ID, "PADEL")).thenReturn(Optional.empty());
        when(bookingDao.findActiveOfClientStrictlyBetween(COMPANERO_ID, PADEL_ID, INICIO.minusHours(24),
                INICIO.plusHours(24)))
                .thenReturn(List.of(new ActiveBooking(3L, COMPANERO_ID, "Beatriz León", PADEL_ID, INICIO.plusHours(2))));
        stubBono(22L, "PADEL", 52L);
        stubSinReservasCercanas(22L, PADEL_ID);

        List<MemberProblem> fallos = assertProblems(() -> service.book(SOCIO_ID,
                new NewBookingDto(PADEL_ID, INICIO, List.of(COMPANERO_NIF, "22222222B", "99999999X"))));

        assertEquals(List.of(
                new MemberProblem(null, "noPass", List.of("Pádel")),
                new MemberProblem(COMPANERO_NIF, "noPass", List.of("Pádel")),
                new MemberProblem(COMPANERO_NIF, "tooSoon", List.of("Pádel", "03-11-2026", LocalTime.of(20, 0))),
                new MemberProblem("99999999X", "notFound", List.of())
        ), fallos);
        verifyNoInsert();
    }

    @Test
    void elGrupoNecesitaAlMenosDosMiembros() {
        stubInstalacion(PADEL);

        assertError("booking.groupTooSmall",
                () -> service.book(SOCIO_ID, new NewBookingDto(PADEL_ID, INICIO, List.of())));
    }

    @Test
    void elGrupoNoPuedeSuperarElAforo() {
        stubInstalacion(PADEL);

        // 5 socios, contando al que reserva, en una pista de aforo 4
        ValidationException e = assertError("booking.groupTooBig", () -> service.book(SOCIO_ID,
                new NewBookingDto(PADEL_ID, INICIO, List.of("1A", "2B", "3C", "4D"))));
        assertEquals(List.of(4), List.of(e.getArgs()));
    }

    @Test
    void elGrupoNecesitaElAforoMinimoDeLaInstalacion() {
        FacilityDto futbol = new FacilityDto(9L, "Campo de fútbol 7",
                new FacilityTypeDto("FOOTBALL_7", TypeUsage.COLLECTIVE), 32, null, 14);
        stubInstalacion(futbol);

        ValidationException e = assertError("booking.groupTooSmall", () -> service.book(SOCIO_ID,
                new NewBookingDto(9L, INICIO, List.of(COMPANERO_NIF))));
        assertEquals(List.of(14, 32), List.of(e.getArgs()));
    }

    @Test
    void elPropioSocioNoCuentaComoCompanero() {
        stubInstalacion(PADEL);
        stubSocioActivo();
        stubCompaneros(new PartnerDto(SOCIO_ID, "20202020Z", "Alberto Suárez"));
        stubSinCursos(PADEL_ID);
        stubReservasDeLaInstalacion(PADEL_ID);
        stubBono(SOCIO_ID, "PADEL", 50L);
        stubSinReservasCercanas(SOCIO_ID, PADEL_ID);

        assertEquals(List.of(new MemberProblem("20202020Z", "notFound", List.of())),
                assertProblems(() -> service.book(SOCIO_ID, new NewBookingDto(PADEL_ID, INICIO, List.of("20202020Z")))));
    }

    // --- Buscar compañeros por DNI ---

    @Test
    void buscaAlCompaneroPorSuDniSinEspaciosNiMinusculas() throws ApplicationException {
        when(clientDao.findActiveByNifs(List.of(COMPANERO_NIF))).thenReturn(List.of(COMPANERO));

        assertEquals(COMPANERO, service.findPartner(SOCIO_ID, " 21212121a "));
    }

    @Test
    void unDniQueNoEsDeUnSocioActivoNoSePuedeAnadir() {
        when(clientDao.findActiveByNifs(List.of("99999999X"))).thenReturn(List.of());

        assertError("booking.partnerNotFound", () -> service.findPartner(SOCIO_ID, "99999999X"));
    }

    @Test
    void noPuedeAnadirseASiMismo() {
        when(clientDao.findActiveByNifs(List.of("20202020Z")))
                .thenReturn(List.of(new PartnerDto(SOCIO_ID, "20202020Z", "Alberto Suárez")));

        assertError("booking.partnerIsYou", () -> service.findPartner(SOCIO_ID, "20202020Z"));
    }

    @Test
    void hayQueEscribirUnDni() {
        assertError("booking.partnerNifRequired", () -> service.findPartner(SOCIO_ID, "  "));
        verifyNoInteractions(clientDao);
    }

    @Test
    void losDniQueYaNoSonDeSociosActivosSeDevuelvenComoDesconocidos() {
        when(clientDao.findActiveByNifs(List.of(COMPANERO_NIF, "99999999X"))).thenReturn(List.of(COMPANERO));

        assertEquals(List.of(COMPANERO, PartnerDto.unknown("99999999X")),
                service.findPartners(List.of(COMPANERO_NIF, "99999999X")));
    }

    @Test
    void unaFranjaColectivaYaReservadaNoAdmiteOtroGrupo() {
        stubInstalacion(PADEL);
        stubSocioActivo();
        stubSinCursos(PADEL_ID);
        stubReservasDeLaInstalacion(PADEL_ID, new ActiveBooking(1L, 30L, "Socio " + 30L, PADEL_ID, INICIO));

        assertError("booking.slotTaken",
                () -> service.book(SOCIO_ID, new NewBookingDto(PADEL_ID, INICIO, List.of(COMPANERO_NIF))));
        verifyNoInsert();
    }

    // --- Horas libres ---

    @Test
    void lasHorasLibresExcluyenLasPasadasLasDeCursoYLasReservadas() throws ApplicationException {
        stubInstalacion(GIMNASIO);
        LocalDate hoy = AHORA.toLocalDate();
        when(courseDao.findByFacilityBetween(GIMNASIO_ID, hoy, hoy))
                .thenReturn(List.of(curso(GIMNASIO_ID, LocalTime.of(12, 0), 120)));
        when(bookingDao.findActiveByFacilityBetween(eq(GIMNASIO_ID), any(), any())).thenReturn(List.of(
                new ActiveBooking(1L, 30L, "Socio " + 30L, GIMNASIO_ID, hoy.atTime(15, 0)),
                new ActiveBooking(2L, 31L, "Socio " + 31L, GIMNASIO_ID, hoy.atTime(15, 0)),
                new ActiveBooking(3L, 32L, "Socio " + 32L, GIMNASIO_ID, hoy.atTime(17, 0))));

        List<AvailableSlotDto> horas = service.availableSlots(GIMNASIO_ID, hoy);

        // A las 10 ya ha empezado; de 12 a 14 hay curso; a las 15 está lleno (aforo 2); a las 17 queda 1 plaza
        assertEquals(List.of(
                        new AvailableSlotDto(LocalTime.of(11, 0), 2), new AvailableSlotDto(LocalTime.of(14, 0), 2),
                        new AvailableSlotDto(LocalTime.of(16, 0), 2), new AvailableSlotDto(LocalTime.of(17, 0), 1),
                        new AvailableSlotDto(LocalTime.of(18, 0), 2), new AvailableSlotDto(LocalTime.of(19, 0), 2),
                        new AvailableSlotDto(LocalTime.of(20, 0), 2), new AvailableSlotDto(LocalTime.of(21, 0), 2)),
                horas);
    }

    @Test
    void enLasColectivasUnaReservaOcupaLaFranjaEntera() throws ApplicationException {
        stubInstalacion(PADEL);
        LocalDate hoy = AHORA.toLocalDate();
        when(bookingDao.findActiveByFacilityBetween(eq(PADEL_ID), any(), any())).thenReturn(List.of(
                new ActiveBooking(1L, 30L, "Socio " + 30L, PADEL_ID, hoy.atTime(15, 0))));

        List<AvailableSlotDto> horas = service.availableSlots(PADEL_ID, hoy);

        assertTrue(horas.stream().noneMatch(h -> h.start().equals(LocalTime.of(15, 0))));
        assertTrue(horas.stream().allMatch(h -> h.freePlaces() == null));
    }

    @Test
    void elDomingoNoHayHorasLibres() throws ApplicationException {
        stubInstalacion(GIMNASIO);

        assertEquals(List.of(), service.availableSlots(GIMNASIO_ID, LocalDate.of(2026, 11, 8)));
        verifyNoInteractions(courseDao);
    }

    // --- Cancelación por un curso ---

    @Test
    void elCursoCancelaLasReservasQueCoincidenYLasDevuelveParaAvisarAlAdministrador() {
        CourseSchedule horario = new CourseSchedule(MANANA, MANANA.plusDays(7), LocalTime.of(18, 0), 60,
                EnumSet.of(DayOfWeek.TUESDAY));
        ActiveBooking coincide = new ActiveBooking(1L, SOCIO_ID, "Socio " + SOCIO_ID, GIMNASIO_ID, MANANA.atTime(18, 0));
        ActiveBooking otraHora = new ActiveBooking(2L, COMPANERO_ID, "Socio " + COMPANERO_ID, GIMNASIO_ID, MANANA.atTime(19, 0));
        ActiveBooking otroDia = new ActiveBooking(3L, COMPANERO_ID, "Socio " + COMPANERO_ID, GIMNASIO_ID, MANANA.plusDays(1).atTime(18, 0));
        when(bookingDao.findActiveByFacilityBetween(eq(GIMNASIO_ID), any(), any()))
                .thenReturn(List.of(coincide, otraHora, otroDia));

        stubInstalacion(GIMNASIO);

        assertEquals(List.of(new CancelledBookingDto("Socio " + SOCIO_ID, "Gimnasio", MANANA.atTime(18, 0))),
                service.cancelForCourse(CURSO_ID, GIMNASIO_ID, horario));

        verify(bookingDao).lockFacility(GIMNASIO_ID);
        verify(bookingDao).cancelByCourse(List.of(1L), CURSO_ID);
    }

    @Test
    void unaReservaQueEmpiezaDuranteLaSesionTambienSeCancela() {
        CourseSchedule horario = new CourseSchedule(MANANA, MANANA, LocalTime.of(17, 30), 60,
                EnumSet.of(DayOfWeek.TUESDAY));
        when(bookingDao.findActiveByFacilityBetween(eq(GIMNASIO_ID), any(), any())).thenReturn(List.of(
                new ActiveBooking(1L, SOCIO_ID, "Socio " + SOCIO_ID, GIMNASIO_ID, MANANA.atTime(17, 0)),
                new ActiveBooking(2L, SOCIO_ID, "Socio " + SOCIO_ID, GIMNASIO_ID, MANANA.atTime(18, 0)),
                new ActiveBooking(3L, SOCIO_ID, "Socio " + SOCIO_ID, GIMNASIO_ID, MANANA.atTime(16, 0))));

        stubInstalacion(GIMNASIO);

        assertEquals(2, service.cancelForCourse(CURSO_ID, GIMNASIO_ID, horario).size());
        verify(bookingDao).cancelByCourse(List.of(1L, 2L), CURSO_ID);
    }

    @Test
    void sinReservasQueCoincidanNoSeCancelaNadaNiHayQueAvisar() {
        CourseSchedule horario = new CourseSchedule(MANANA, MANANA, LocalTime.of(9, 0), 60,
                EnumSet.of(DayOfWeek.TUESDAY));
        when(bookingDao.findActiveByFacilityBetween(eq(GIMNASIO_ID), any(), any())).thenReturn(List.of(
                new ActiveBooking(1L, SOCIO_ID, "Socio " + SOCIO_ID, GIMNASIO_ID, MANANA.atTime(18, 0))));

        assertEquals(List.of(), service.cancelForCourse(CURSO_ID, GIMNASIO_ID, horario));
        verify(bookingDao, never()).cancelByCourse(anyCollection(), anyLong());
    }

    // --- Utilidades ---

    private void stubInstalacion(FacilityDto facility) {
        when(facilityDao.getById(facility.id())).thenReturn(Optional.of(facility));
    }

    private void stubSocioActivo() {
        when(clientDao.existsActive(SOCIO_ID)).thenReturn(true);
    }

    private void stubCompaneros(PartnerDto... companeros) {
        when(clientDao.findActiveByNifs(any())).thenReturn(List.of(companeros));
    }

    private void stubSinCursos(long facilityId) {
        when(courseDao.findByFacilityBetween(facilityId, MANANA, MANANA)).thenReturn(List.of());
    }

    private void stubReservasDeLaInstalacion(long facilityId, ActiveBooking... reservas) {
        when(bookingDao.findActiveByFacilityBetween(facilityId, INICIO.minusHours(1), INICIO.plusHours(1)))
                .thenReturn(List.of(reservas));
    }

    private void stubBono(long clientId, String type, long passId) {
        when(bookingDao.findUnusedPass(clientId, type)).thenReturn(Optional.of(passId));
    }

    private void stubSinReservasCercanas(long clientId, long facilityId) {
        when(bookingDao.findActiveOfClientStrictlyBetween(clientId, facilityId, INICIO.minusHours(24),
                INICIO.plusHours(24))).thenReturn(List.of());
    }

    private void verifyNoInsert() {
        verify(bookingDao, never()).insert(anyLong(), anyLong(), any(), anyLong());
    }

    private static Course curso(long facilityId, LocalTime inicio, int duracion) {
        return new Course(CURSO_ID, "Spinning", new CourseSchedule(MANANA.minusDays(7), MANANA.plusDays(7), inicio,
                duracion, EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.SATURDAY)), 10, facilityId, null);
    }

    private static List<MemberProblem> assertProblems(Executable action) {
        return assertThrows(BookingMembersException.class, action).getProblems();
    }

    private static ValidationException assertError(String key, Executable action) {
        ValidationException e = assertThrows(ValidationException.class, action);
        assertEquals(key, e.getKey());
        return e;
    }
}
