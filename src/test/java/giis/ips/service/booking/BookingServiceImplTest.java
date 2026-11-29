package giis.ips.service.booking;

import giis.ips.domain.model.audit.AuditAction;
import giis.ips.domain.model.audit.AuditActor;
import giis.ips.domain.model.audit.AuditDetails;
import giis.ips.service.audit.AuditLog;
import giis.ips.config.ClubHours;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.BookingMembersException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.booking.ActiveBooking;
import giis.ips.domain.model.booking.BookingCancellation;
import giis.ips.domain.model.booking.CancellableBooking;
import giis.ips.domain.model.booking.CancellationStatus;
import giis.ips.domain.model.booking.ClientBookingDto;
import giis.ips.domain.model.booking.BookingStatus;
import giis.ips.domain.model.booking.BookingFormData;
import giis.ips.domain.model.booking.AvailableSlotDto;
import giis.ips.domain.model.booking.CancelledBookingDto;
import giis.ips.domain.model.booking.CancellationReason;
import giis.ips.domain.model.booking.MemberProblem;
import giis.ips.domain.model.booking.NewBookingDto;
import giis.ips.domain.model.booking.PartnerDto;
import giis.ips.domain.model.course.Course;
import giis.ips.domain.model.course.CourseSchedule;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.repair.RepairOrderDto;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.facility.BookType;
import giis.ips.service.client.ClientDao;
import giis.ips.service.course.CourseDao;
import giis.ips.service.facility.FacilityDao;
import giis.ips.service.rental.RentalDao;
import giis.ips.service.repair.RepairOrderDao;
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
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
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
            new FacilityTypeDto("GYM", BookType.INDIVIDUAL), 2, null);
    private static final FacilityDto PADEL = new FacilityDto(PADEL_ID, "Pádel",
            new FacilityTypeDto("PADEL", BookType.COLLECTIVE), 4, null, 2);
    private static final String COMPANERO_NIF = "21212121A";
    private static final PartnerDto COMPANERO = new PartnerDto(COMPANERO_ID, COMPANERO_NIF, "Beatriz León");

    @Mock
    private AuditLog auditLog;

    @Mock
    private BookingDao bookingDao;

    @Mock
    private FacilityDao facilityDao;

    @Mock
    private CourseDao courseDao;

    @Mock
    private ClientDao clientDao;

    @Mock
    private RentalDao rentalDao;

    @Mock
    private RepairOrderDao repairOrderDao;

    private BookingServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new BookingServiceImpl(bookingDao, facilityDao, courseDao, clientDao, rentalDao, repairOrderDao,
                new ClubHours(LocalTime.of(8, 0), LocalTime.of(22, 0)), RELOJ, auditLog);
    }

    // --- Reserva individual ---

    @Test
    void reservaIndividualGastaUnBonoDelSocio() throws ApplicationException {
        stubInstalacion(GIMNASIO);
        stubSocioActivo();
        stubSinCursos(GIMNASIO_ID);
        stubReservasDeLaInstalacion(GIMNASIO_ID);
        stubBono(SOCIO_ID, "GYM", 50L);
        stubSinReservasCercanas(SOCIO_ID, "GYM");
        when(bookingDao.insert(50L, GIMNASIO_ID, INICIO, 1, SOCIO_ID)).thenReturn(9L);

        assertEquals(9L, service.book(SOCIO_ID, new NewBookingDto(GIMNASIO_ID, INICIO, List.of())));
        verify(bookingDao).lockFacility(GIMNASIO_ID);
        verify(auditLog).record(AuditActor.user(SOCIO_ID), AuditAction.BOOKING_CREATED, 9L,
                AuditDetails.of("facility", "Gimnasio", "start", INICIO, "hours", 1));
    }

    @Test
    void sinBonoNoSePuedeReservar() {
        stubInstalacion(GIMNASIO);
        stubSocioActivo();
        stubSinCursos(GIMNASIO_ID);
        stubReservasDeLaInstalacion(GIMNASIO_ID);
        when(bookingDao.findOldestPassIdWithUses(SOCIO_ID, "GYM")).thenReturn(Optional.empty());

        assertEquals(List.of(new MemberProblem(null, "noPass", List.of("Gimnasio"))),
                assertProblems(() -> service.book(SOCIO_ID, new NewBookingDto(GIMNASIO_ID, INICIO, List.of()))));
        verifyNoInsert();
    }

    @Test
    void noSePuedenReservarMasDeDosHorasDelMismoTipoEn24Horas() {
        stubInstalacion(GIMNASIO);
        stubSocioActivo();
        stubSinCursos(GIMNASIO_ID);
        stubReservasDeLaInstalacion(GIMNASIO_ID);
        stubBono(SOCIO_ID, "GYM", 50L);
        // Ya tiene 2 horas 23 horas antes: con la nueva serían 3 en el mismo periodo de 24 horas
        stubReservasDelSocio(SOCIO_ID, "GYM", new ActiveBooking(3L, SOCIO_ID, "Socio " + SOCIO_ID, GIMNASIO_ID,
                INICIO.minusHours(23), 2, null));

        assertEquals(List.of(new MemberProblem(null, "hoursLimit", List.of("Gimnasio", "02-11-2026", LocalTime.of(19, 0), 2))),
                assertProblems(() -> service.book(SOCIO_ID, new NewBookingDto(GIMNASIO_ID, INICIO, List.of()))));
        verifyNoInsert();
    }

    @Test
    void sePuedenReservarDosHorasSueltasDelMismoTipoEn24Horas() throws ApplicationException {
        stubInstalacion(GIMNASIO);
        stubSocioActivo();
        stubSinCursos(GIMNASIO_ID);
        stubReservasDeLaInstalacion(GIMNASIO_ID);
        stubBono(SOCIO_ID, "GYM", 50L);
        stubReservasDelSocio(SOCIO_ID, "GYM",
                new ActiveBooking(3L, SOCIO_ID, "Socio " + SOCIO_ID, GIMNASIO_ID, INICIO.minusHours(1)));
        when(bookingDao.insert(50L, GIMNASIO_ID, INICIO, 1, SOCIO_ID)).thenReturn(9L);

        assertEquals(9L, service.book(SOCIO_ID, new NewBookingDto(GIMNASIO_ID, INICIO, List.of())));
    }

    @Test
    void unaHoraAntesYOtraDespuesQueNoCabenEnLasMismas24HorasNoSeSuman() throws ApplicationException {
        stubInstalacion(GIMNASIO);
        stubSocioActivo();
        stubSinCursos(GIMNASIO_ID);
        stubReservasDeLaInstalacion(GIMNASIO_ID);
        stubBono(SOCIO_ID, "GYM", 50L);
        // Una hora 23 horas antes y otra 23 horas después: están a 46 horas, así que en ningún periodo de 24 horas
        // hay más de 2 (la nueva con una de las dos)
        stubReservasDelSocio(SOCIO_ID, "GYM",
                new ActiveBooking(3L, SOCIO_ID, "Socio " + SOCIO_ID, GIMNASIO_ID, INICIO.minusHours(23)),
                new ActiveBooking(4L, SOCIO_ID, "Socio " + SOCIO_ID, GIMNASIO_ID, INICIO.plusHours(23)));
        when(bookingDao.insert(50L, GIMNASIO_ID, INICIO, 1, SOCIO_ID)).thenReturn(9L);

        assertEquals(9L, service.book(SOCIO_ID, new NewBookingDto(GIMNASIO_ID, INICIO, List.of())));
    }

    @Test
    void tresHorasEnLasMismas24HorasNoSePuedenAunqueHayaReservasAAmbosLados() {
        stubInstalacion(GIMNASIO);
        stubSocioActivo();
        stubSinCursos(GIMNASIO_ID);
        stubReservasDeLaInstalacion(GIMNASIO_ID);
        stubBono(SOCIO_ID, "GYM", 50L);
        // Una 12 horas antes y otra 11 horas después: caben las tres en 24 horas
        stubReservasDelSocio(SOCIO_ID, "GYM",
                new ActiveBooking(3L, SOCIO_ID, "Socio " + SOCIO_ID, GIMNASIO_ID, INICIO.minusHours(12)),
                new ActiveBooking(4L, SOCIO_ID, "Socio " + SOCIO_ID, GIMNASIO_ID, INICIO.plusHours(11)));

        assertEquals("hoursLimit", assertProblems(() -> service.book(SOCIO_ID,
                new NewBookingDto(GIMNASIO_ID, INICIO, List.of()))).get(0).reason());
        verifyNoInsert();
    }

    @Test
    void deLasAnterioresSoloCuentanLasHorasQueCaenEnLas24Horas() {
        stubInstalacion(GIMNASIO);
        stubSocioActivo();
        stubSinCursos(GIMNASIO_ID);
        stubReservasDeLaInstalacion(GIMNASIO_ID);
        stubBono(SOCIO_ID, "GYM", 50L);
        // Empezó 24 horas antes y dura 2: su segunda hora (23 horas antes) cae en las mismas 24 horas que la nueva,
        // y con otra 10 horas antes serían 3
        stubReservasDelSocio(SOCIO_ID, "GYM",
                new ActiveBooking(3L, SOCIO_ID, "Socio " + SOCIO_ID, GIMNASIO_ID, INICIO.minusHours(24), 2, null),
                new ActiveBooking(4L, SOCIO_ID, "Socio " + SOCIO_ID, GIMNASIO_ID, INICIO.minusHours(10)));

        assertEquals("hoursLimit", assertProblems(() -> service.book(SOCIO_ID,
                new NewBookingDto(GIMNASIO_ID, INICIO, List.of()))).get(0).reason());
        verifyNoInsert();
    }

    @Test
    void unaReservaQueTerminaMasDe23HorasAntesNoCuenta() throws ApplicationException {
        stubInstalacion(GIMNASIO);
        stubSocioActivo();
        stubSinCursos(GIMNASIO_ID);
        stubReservasDeLaInstalacion(GIMNASIO_ID);
        stubBono(SOCIO_ID, "GYM", 50L);
        // Empezó 25 horas antes y dura 2: termina 23 horas antes, así que no cabe en 24 horas con la nueva
        stubReservasDelSocio(SOCIO_ID, "GYM",
                new ActiveBooking(3L, SOCIO_ID, "Socio " + SOCIO_ID, GIMNASIO_ID, INICIO.minusHours(25), 2, null),
                new ActiveBooking(4L, SOCIO_ID, "Socio " + SOCIO_ID, GIMNASIO_ID, INICIO.minusHours(10)));
        when(bookingDao.insert(50L, GIMNASIO_ID, INICIO, 1, SOCIO_ID)).thenReturn(9L);

        assertEquals(9L, service.book(SOCIO_ID, new NewBookingDto(GIMNASIO_ID, INICIO, List.of())));
    }

    @Test
    void conReservasAlDiaSiguienteNoSePuedeReservarLaNocheAnterior() {
        stubInstalacion(GIMNASIO);
        stubSocioActivo();
        stubSinCursos(GIMNASIO_ID);
        stubReservasDeLaInstalacion(GIMNASIO_ID);
        stubBono(SOCIO_ID, "GYM", 50L);
        // Reserva nueva a las 18:00; ya tiene al día siguiente a las 9:00 y a las 17:00 (las dos a menos de 24 h)
        stubReservasDelSocio(SOCIO_ID, "GYM",
                new ActiveBooking(3L, SOCIO_ID, "Socio " + SOCIO_ID, GIMNASIO_ID, INICIO.plusHours(15)),
                new ActiveBooking(4L, SOCIO_ID, "Socio " + SOCIO_ID, GIMNASIO_ID, INICIO.plusHours(23)));

        assertEquals("hoursLimit", assertProblems(() -> service.book(SOCIO_ID,
                new NewBookingDto(GIMNASIO_ID, INICIO, List.of()))).get(0).reason());
        verifyNoInsert();
    }

    @Test
    void variasReservasIndividualesCompartenLaFranjaMientrasQuedeAforo() throws ApplicationException {
        stubInstalacion(GIMNASIO);
        stubSocioActivo();
        stubSinCursos(GIMNASIO_ID);
        stubReservasDeLaInstalacion(GIMNASIO_ID, new ActiveBooking(1L, 30L, "Socio " + 30L, GIMNASIO_ID, INICIO));
        stubBono(SOCIO_ID, "GYM", 50L);
        stubSinReservasCercanas(SOCIO_ID, "GYM");
        when(bookingDao.insert(50L, GIMNASIO_ID, INICIO, 1, SOCIO_ID)).thenReturn(9L);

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
        stubSinReservasCercanas(SOCIO_ID, "GYM");

        service.book(SOCIO_ID, new NewBookingDto(GIMNASIO_ID, INICIO, List.of()));

        verify(bookingDao).insert(50L, GIMNASIO_ID, INICIO, 1, SOCIO_ID);
    }

    @Test
    void noSePuedeReservarUnDiaQueLaInstalacionEstaAlquiladaAUnaEmpresa() {
        stubInstalacion(GIMNASIO);
        stubSocioActivo();
        when(rentalDao.existsActiveOn(GIMNASIO_ID, MANANA)).thenReturn(true);

        assertError("booking.rented",
                () -> service.book(SOCIO_ID, new NewBookingDto(GIMNASIO_ID, INICIO, List.of())));
        verify(bookingDao).lockFacility(GIMNASIO_ID);
        verifyNoInsert();
    }

    @Test
    void unDiaAlquiladoAUnaEmpresaNoTieneHorasLibres() throws ApplicationException {
        stubInstalacion(GIMNASIO);
        when(rentalDao.existsActiveOn(GIMNASIO_ID, MANANA)).thenReturn(true);

        assertEquals(List.of(), service.availableSlots(GIMNASIO_ID, MANANA, 1));
        verifyNoInteractions(courseDao);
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
    void sePuedeReservarUnaFranjaConLaSesionDelCursoCancelada() throws ApplicationException {
        stubInstalacion(GIMNASIO);
        stubSocioActivo();
        when(courseDao.findByFacilityBetween(GIMNASIO_ID, MANANA, MANANA))
                .thenReturn(List.of(curso(GIMNASIO_ID, LocalTime.of(17, 30), 60)));
        when(repairOrderDao.findBlockingBetween(GIMNASIO_ID, MANANA.atStartOfDay(), MANANA.plusDays(1).atStartOfDay()))
                .thenReturn(List.of(ordenDeReparacion(GIMNASIO_ID, MANANA.atTime(17, 0), INICIO)));
        stubBono(SOCIO_ID, "GYM", 50L);
        stubSinReservasCercanas(SOCIO_ID, "GYM");

        service.book(SOCIO_ID, new NewBookingDto(GIMNASIO_ID, INICIO, List.of()));

        verify(bookingDao).insert(50L, GIMNASIO_ID, INICIO, 1, SOCIO_ID);
    }

    @Test
    void siLaOrdenSeCerroAntesDeLaSesionLaFranjaSigueOcupadaPorElCurso() {
        stubInstalacion(GIMNASIO);
        stubSocioActivo();
        when(courseDao.findByFacilityBetween(GIMNASIO_ID, MANANA, MANANA))
                .thenReturn(List.of(curso(GIMNASIO_ID, LocalTime.of(17, 30), 60)));
        RepairOrderDto cerrada = new RepairOrderDto(1L, 3L, GIMNASIO_ID, 9L, "Cambiar el cristal", 4,
                MANANA.atStartOfDay(), MANANA.atTime(8, 0), MANANA.atTime(12, 0), MANANA.atTime(9, 0), 9L);
        when(repairOrderDao.findBlockingBetween(GIMNASIO_ID, MANANA.atStartOfDay(), MANANA.plusDays(1).atStartOfDay()))
                .thenReturn(List.of(cerrada));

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
        stubSinReservasCercanas(SOCIO_ID, "PADEL");
        stubSinReservasCercanas(COMPANERO_ID, "PADEL");
        when(bookingDao.insert(50L, PADEL_ID, INICIO, 1, SOCIO_ID)).thenReturn(9L);
        when(bookingDao.insert(51L, PADEL_ID, INICIO, 1, SOCIO_ID)).thenReturn(10L);

        assertEquals(9L, service.book(SOCIO_ID, new NewBookingDto(PADEL_ID, INICIO, List.of(COMPANERO_NIF))));
        verify(auditLog).record(AuditActor.user(SOCIO_ID), AuditAction.BOOKING_CREATED, 9L, AuditDetails.of(
                "facility", "Pádel",
                "start", INICIO,
                "hours", 1,
                "partners", List.of("Beatriz León"),
                "partnerNifs", List.of(COMPANERO_NIF),
                "partnerBookingIds", List.of(10L)));
    }

    @Test
    void siVariosMiembrosNoCumplenSeDevuelvenTodosLosFallosYNadieReserva() {
        PartnerDto otro = new PartnerDto(22L, "22222222B", "Carlos Gil");
        stubInstalacion(PADEL);
        stubSocioActivo();
        stubCompaneros(COMPANERO, otro);
        stubSinCursos(PADEL_ID);
        stubReservasDeLaInstalacion(PADEL_ID);
        when(bookingDao.findOldestPassIdWithUses(SOCIO_ID, "PADEL")).thenReturn(Optional.empty());
        stubSinReservasCercanas(SOCIO_ID, "PADEL");
        when(bookingDao.findOldestPassIdWithUses(COMPANERO_ID, "PADEL")).thenReturn(Optional.empty());
        stubReservasDelSocio(COMPANERO_ID, "PADEL",
                new ActiveBooking(3L, COMPANERO_ID, "Beatriz León", PADEL_ID, INICIO.plusHours(2), 2, null));
        stubBono(22L, "PADEL", 52L);
        stubSinReservasCercanas(22L, "PADEL");

        List<MemberProblem> fallos = assertProblems(() -> service.book(SOCIO_ID,
                new NewBookingDto(PADEL_ID, INICIO, List.of(COMPANERO_NIF, "22222222B", "99999999X"))));

        assertEquals(List.of(
                new MemberProblem(null, "noPass", List.of("Pádel")),
                new MemberProblem(COMPANERO_NIF, "noPass", List.of("Pádel")),
                new MemberProblem(COMPANERO_NIF, "hoursLimit", List.of("Pádel", "03-11-2026", LocalTime.of(20, 0), 2)),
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
                new FacilityTypeDto("FOOTBALL", BookType.COLLECTIVE), 32, null, 14);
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
        stubSinReservasCercanas(SOCIO_ID, "PADEL");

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

        List<AvailableSlotDto> horas = service.availableSlots(GIMNASIO_ID, hoy, 1);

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

        List<AvailableSlotDto> horas = service.availableSlots(PADEL_ID, hoy, 1);

        assertTrue(horas.stream().noneMatch(h -> h.start().equals(LocalTime.of(15, 0))));
        assertTrue(horas.stream().allMatch(h -> h.freePlaces() == null));
    }

    @Test
    void elDomingoNoHayHorasLibres() throws ApplicationException {
        stubInstalacion(GIMNASIO);

        assertEquals(List.of(), service.availableSlots(GIMNASIO_ID, LocalDate.of(2026, 11, 8), 1));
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
        // Queda constancia, a nombre del sistema, de cada reserva cancelada y del uso que se le devuelve al socio
        verify(auditLog).record(AuditActor.SYSTEM, AuditAction.BOOKING_CANCELLED_BY_COURSE, 1L, AuditDetails.of(
                "courseId", CURSO_ID,
                "clientId", SOCIO_ID,
                "client", "Socio " + SOCIO_ID,
                "facility", "Gimnasio",
                "start", MANANA.atTime(18, 0),
                "hours", 1,
                "usesReturned", 2));
        verifyNoMoreInteractions(auditLog);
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
    void elClubCancelaPorUnMotivoQueNoEsUnCursoLasReservasQueSeSolapan() {
        ActiveBooking coincide = new ActiveBooking(1L, SOCIO_ID, "Socio " + SOCIO_ID, GIMNASIO_ID, MANANA.atTime(18, 0));
        ActiveBooking otraHora = new ActiveBooking(2L, COMPANERO_ID, "Socio " + COMPANERO_ID, GIMNASIO_ID, MANANA.atTime(20, 0));
        when(bookingDao.findActiveByFacilityBetween(eq(GIMNASIO_ID), any(), any()))
                .thenReturn(List.of(coincide, otraHora));
        stubInstalacion(GIMNASIO);

        List<CancelledBookingDto> canceladas = service.cancelByClub(GIMNASIO_ID, MANANA.atTime(17, 30),
                MANANA.atTime(19, 0), CancellationReason.REPAIR);

        assertEquals(List.of(new CancelledBookingDto("Socio " + SOCIO_ID, "Gimnasio", MANANA.atTime(18, 0))), canceladas);
        verify(bookingDao).lockFacility(GIMNASIO_ID);
        verify(bookingDao).cancelByClub(List.of(1L), CancellationReason.REPAIR);
    }

    @Test
    void unCursoNoSeCancelaPorElMetodoGenericoDelClub() {
        assertThrows(IllegalArgumentException.class, () -> service.cancelByClub(GIMNASIO_ID,
                MANANA.atTime(17, 0), MANANA.atTime(19, 0), CancellationReason.COURSE));
    }

    @Test
    void sinReservasQueCoincidanNoSeCancelaNadaNiHayQueAvisar() {
        CourseSchedule horario = new CourseSchedule(MANANA, MANANA, LocalTime.of(9, 0), 60,
                EnumSet.of(DayOfWeek.TUESDAY));
        when(bookingDao.findActiveByFacilityBetween(eq(GIMNASIO_ID), any(), any())).thenReturn(List.of(
                new ActiveBooking(1L, SOCIO_ID, "Socio " + SOCIO_ID, GIMNASIO_ID, MANANA.atTime(18, 0))));

        assertEquals(List.of(), service.cancelForCourse(CURSO_ID, GIMNASIO_ID, horario));
        verify(bookingDao, never()).cancelByCourse(anyCollection(), anyLong());
        verifyNoInteractions(auditLog);
    }

    // --- Grupo ---

    @Test
    void anadirUnCompaneroNormalizaElGrupoYNoLoRepite() throws ApplicationException {
        when(clientDao.findActiveByNifs(List.of(COMPANERO_NIF))).thenReturn(List.of(COMPANERO));

        assertEquals(List.of("33333333P", COMPANERO_NIF),
                service.addPartner(SOCIO_ID, List.of(" 33333333p ", ""), "21212121a"));
        assertEquals(List.of(COMPANERO_NIF), service.addPartner(SOCIO_ID, List.of(COMPANERO_NIF), COMPANERO_NIF));
    }

    @Test
    void noSeAnadeAlGrupoUnDniQueNoEsDeUnSocio() {
        when(clientDao.findActiveByNifs(List.of("99999999X"))).thenReturn(List.of());

        assertError("booking.partnerNotFound", () -> service.addPartner(SOCIO_ID, List.of(), "99999999X"));
    }

    @Test
    void quitarUnCompaneroDejaElRestoDelGrupo() {
        assertEquals(List.of("44444444A"), service.removePartner(List.of("33333333P", "44444444a"), "33333333p"));
        assertEquals(List.of(), service.removePartner(null, "33333333P"));
    }

    // --- Instalaciones que no se reservan, plazo de 72 horas y duración ---

    private static final FacilityDto RECEPCION = new FacilityDto(7L, "Recepción",
            new FacilityTypeDto("OTHER", BookType.NONE), 10, null);

    @Test
    void unaInstalacionQueNoSeReservaNoAdmiteReservasNiTieneHorasLibres() {
        stubInstalacion(RECEPCION);

        assertError("booking.notBookable", () -> service.book(SOCIO_ID, new NewBookingDto(7L, INICIO, List.of())));
        assertError("booking.notBookable", () -> service.availableSlots(7L, MANANA, 1));
        verifyNoInsert();
    }

    @Test
    void soloSePuedeReservarEnLasProximas72Horas() {
        stubInstalacion(GIMNASIO);

        // Ahora es lunes a las 10:00: el jueves a las 11:00 ya pasa de 72 horas
        ValidationException e = assertError("booking.tooFarAhead", () -> service.book(SOCIO_ID,
                new NewBookingDto(GIMNASIO_ID, AHORA.plusHours(73), List.of())));
        assertEquals(List.of(72L), List.of(e.getArgs()));
    }

    @Test
    void lasReservasDuranUnaODosHoras() {
        stubInstalacion(GIMNASIO);

        assertError("booking.invalidHours", () -> service.book(SOCIO_ID,
                new NewBookingDto(GIMNASIO_ID, INICIO, List.of(), 3)));
        assertError("booking.invalidHours", () -> service.book(SOCIO_ID,
                new NewBookingDto(GIMNASIO_ID, INICIO, List.of(), 0)));
    }

    @Test
    void unaReservaDeDosHorasGastaUnSoloUso() throws ApplicationException {
        stubInstalacion(GIMNASIO);
        stubSocioActivo();
        stubSinCursos(GIMNASIO_ID);
        stubReservasDeLaInstalacion(GIMNASIO_ID, 2);
        stubBono(SOCIO_ID, "GYM", 50L);
        stubSinReservasCercanas(SOCIO_ID, "GYM");
        when(bookingDao.insert(50L, GIMNASIO_ID, INICIO, 2, SOCIO_ID)).thenReturn(9L);

        assertEquals(9L, service.book(SOCIO_ID, new NewBookingDto(GIMNASIO_ID, INICIO, List.of(), 2)));
        verify(bookingDao).insert(anyLong(), anyLong(), any(), anyInt(), anyLong());
    }

    @Test
    void unaReservaDeDosHorasNecesitaSitioEnLasDos() {
        stubInstalacion(GIMNASIO);
        stubSocioActivo();
        stubSinCursos(GIMNASIO_ID);
        // A las 18:00 está libre, pero a las 19:00 ya están las 2 plazas del aforo
        stubReservasDeLaInstalacion(GIMNASIO_ID, 2,
                new ActiveBooking(1L, 30L, "Socio " + 30L, GIMNASIO_ID, INICIO.plusHours(1)),
                new ActiveBooking(2L, 31L, "Socio " + 31L, GIMNASIO_ID, INICIO.plusHours(1)));

        assertError("booking.slotFull", () -> service.book(SOCIO_ID,
                new NewBookingDto(GIMNASIO_ID, INICIO, List.of(), 2)));
        verifyNoInsert();
    }

    @Test
    void unaReservaDeDosHorasQueEmpezoAntesOcupaLaFranja() {
        stubInstalacion(PADEL);
        stubSocioActivo();
        stubSinCursos(PADEL_ID);
        // Un grupo tiene la pista de 17:00 a 19:00
        stubReservasDeLaInstalacion(PADEL_ID, new ActiveBooking(1L, 30L, "Socio " + 30L, PADEL_ID,
                INICIO.minusHours(1), 2, "Pádel"));

        assertError("booking.slotTaken", () -> service.book(SOCIO_ID,
                new NewBookingDto(PADEL_ID, INICIO, List.of(COMPANERO_NIF))));
        verifyNoInsert();
    }

    @Test
    void lasHorasLibresDeDosHorasDebenCaberAntesDelCierreYSinCurso() throws ApplicationException {
        stubInstalacion(GIMNASIO);
        when(courseDao.findByFacilityBetween(GIMNASIO_ID, MANANA, MANANA))
                .thenReturn(List.of(curso(GIMNASIO_ID, LocalTime.of(12, 0), 60)));
        when(bookingDao.findActiveByFacilityBetween(eq(GIMNASIO_ID), any(), any())).thenReturn(List.of());

        List<AvailableSlotDto> horas = service.availableSlots(GIMNASIO_ID, MANANA, 2);

        // De 11:00 a 13:00 y de 12:00 a 14:00 coinciden con el curso; a las 21:00 no caben dos horas antes de las 22:00
        assertEquals(List.of(8, 9, 10, 13, 14, 15, 16, 17, 18, 19, 20),
                horas.stream().map(h -> h.start().getHour()).toList());
    }

    private static RepairOrderDto ordenDeReparacion(long facilityId, LocalDateTime inicio, LocalDateTime fin) {
        return new RepairOrderDto(1L, 3L, facilityId, 9L, "Cambiar el cristal", 2, inicio.minusDays(1), inicio, fin,
                null, null);
    }

    @Test
    void noSePuedeReservarUnaFranjaConOrdenDeReparacion() {
        stubInstalacion(GIMNASIO);
        stubSocioActivo();
        when(repairOrderDao.findBlockingBetween(GIMNASIO_ID, MANANA.atStartOfDay(), MANANA.plusDays(1).atStartOfDay()))
                .thenReturn(List.of(ordenDeReparacion(GIMNASIO_ID, INICIO.minusHours(1), INICIO.plusHours(2))));

        assertError("booking.underRepair",
                () -> service.book(SOCIO_ID, new NewBookingDto(GIMNASIO_ID, INICIO, List.of())));
        verifyNoInsert();
    }

    @Test
    void noSeOfrecenHorasConOrdenDeReparacion() throws ApplicationException {
        stubInstalacion(GIMNASIO);
        when(courseDao.findByFacilityBetween(GIMNASIO_ID, MANANA, MANANA)).thenReturn(List.of());
        when(bookingDao.findActiveByFacilityBetween(eq(GIMNASIO_ID), any(), any())).thenReturn(List.of());
        when(repairOrderDao.findBlockingBetween(GIMNASIO_ID, MANANA.atStartOfDay(), MANANA.plusDays(1).atStartOfDay()))
                .thenReturn(List.of(ordenDeReparacion(GIMNASIO_ID, MANANA.atTime(10, 0), MANANA.atTime(12, 0))));

        List<Integer> horas = service.availableSlots(GIMNASIO_ID, MANANA, 1).stream()
                .map(h -> h.start().getHour()).toList();

        assertEquals(List.of(8, 9, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21), horas);
    }

    @Test
    void cancelarPorReparacionDelegaEnElDao() {
        when(bookingDao.cancelForRepair(GIMNASIO_ID, INICIO, INICIO.plusHours(3))).thenReturn(4);

        assertEquals(4, service.cancelBookingsForRepair(GIMNASIO_ID, INICIO, INICIO.plusHours(3)));
    }

    @Test
    void contarPorReparacionDelegaEnElDaoSinCancelarNada() {
        when(bookingDao.countForRepair(GIMNASIO_ID, INICIO, INICIO.plusHours(3))).thenReturn(4);

        assertEquals(4, service.countBookingsForRepair(GIMNASIO_ID, INICIO, INICIO.plusHours(3)));
        verify(bookingDao, never()).cancelForRepair(anyLong(), any(), any());
    }

    @Test
    void noSeOfrecenHorasMasAllaDe72Horas() throws ApplicationException {
        stubInstalacion(GIMNASIO);
        LocalDate jueves = AHORA.toLocalDate().plusDays(3);
        when(courseDao.findByFacilityBetween(GIMNASIO_ID, jueves, jueves)).thenReturn(List.of());
        when(bookingDao.findActiveByFacilityBetween(eq(GIMNASIO_ID), any(), any())).thenReturn(List.of());

        assertEquals(List.of(8, 9, 10), service.availableSlots(GIMNASIO_ID, jueves, 1).stream()
                .map(h -> h.start().getHour()).toList());
    }

    @Test
    void lasHorasCuentanParaCualquierInstalacionDelMismoTipo() {
        stubInstalacion(GIMNASIO);
        stubSocioActivo();
        stubSinCursos(GIMNASIO_ID);
        stubReservasDeLaInstalacion(GIMNASIO_ID);
        stubBono(SOCIO_ID, "GYM", 50L);
        // Las 2 horas que ya tiene son de otro gimnasio (8): también cuentan
        stubReservasDelSocio(SOCIO_ID, "GYM", new ActiveBooking(3L, SOCIO_ID, "Socio " + SOCIO_ID, 8L,
                INICIO.minusHours(5), 2, "Gimnasio Norte"));

        assertEquals(List.of(new MemberProblem(null, "hoursLimit", List.of("Gimnasio Norte", "03-11-2026", LocalTime.of(13, 0), 2))),
                assertProblems(() -> service.book(SOCIO_ID, new NewBookingDto(GIMNASIO_ID, INICIO, List.of()))));
        verifyNoInsert();
    }

    // --- Datos del formulario y panel del socio ---

    @Test
    void elFormularioSoloOfreceLoQueSeReservaYLosDiasDelPlazo() {
        when(facilityDao.getAll()).thenReturn(List.of(GIMNASIO, PADEL, RECEPCION));
        when(bookingDao.countUnusedPasses(SOCIO_ID)).thenReturn(Map.of("GYM", 3));

        BookingFormData form = service.formData(SOCIO_ID, 7L, AHORA.toLocalDate().plusDays(10), 5);

        assertEquals(List.of(GIMNASIO, PADEL), form.facilities());
        assertEquals(Map.of("GYM", 1L, "PADEL", 1L), form.facilityTypeCounts());
        assertEquals(Map.of("GYM", 3), form.passes());
        // De lunes a jueves; el plazo de 72 horas acaba el jueves a las 10:00
        assertEquals(List.of(2, 3, 4, 5), form.days().stream().map(d -> d.date().getDayOfMonth()).toList());
        // Lo elegido que no vale se sustituye: la recepción no se reserva, el día queda fuera y 5 horas no se puede
        assertNull(form.facility());
        assertEquals(AHORA.toLocalDate(), form.date());
        assertEquals(1, form.hours());
        assertEquals(List.of(), form.slots());
    }

    @Test
    void elFormularioCalculaLasHorasLibresDeLaInstalacionElegida() {
        when(facilityDao.getAll()).thenReturn(List.of(GIMNASIO));
        when(bookingDao.countUnusedPasses(SOCIO_ID)).thenReturn(Map.of());
        when(courseDao.findByFacilityBetween(GIMNASIO_ID, MANANA, MANANA)).thenReturn(List.of());
        when(bookingDao.findActiveByFacilityBetween(eq(GIMNASIO_ID), any(), any())).thenReturn(List.of());

        BookingFormData form = service.formData(SOCIO_ID, GIMNASIO_ID, MANANA, 2);

        assertEquals(GIMNASIO, form.facility());
        assertEquals(MANANA, form.date());
        assertEquals(2, form.hours());
        assertEquals(LocalTime.of(8, 0), form.slots().get(0).start());
        assertEquals(LocalTime.of(20, 0), form.slots().get(form.slots().size() - 1).start());
    }

    @Test
    void elFormularioMarcaLasHorasQuePasanDelLimiteYMuestraLasReservasDelDia() {
        when(facilityDao.getAll()).thenReturn(List.of(GIMNASIO));
        when(bookingDao.countUnusedPasses(SOCIO_ID)).thenReturn(Map.of("GYM", 3));
        when(courseDao.findByFacilityBetween(GIMNASIO_ID, MANANA, MANANA)).thenReturn(List.of());
        when(bookingDao.findActiveByFacilityBetween(eq(GIMNASIO_ID), any(), any())).thenReturn(List.of());
        // Ya tiene 2 horas de gimnasio mañana de 10:00 a 12:00: cualquier otra hora de ese día cae en las mismas 24 horas
        when(bookingDao.findActiveOfClientByTypeStrictlyBetween(eq(SOCIO_ID), eq("GYM"), any(), any())).thenReturn(List.of(
                new ActiveBooking(4L, SOCIO_ID, "Socio " + SOCIO_ID, GIMNASIO_ID, MANANA.atTime(10, 0), 2, "Gimnasio")));
        ClientBookingDto suya = reservaDelSocio(4L, MANANA.atTime(10, 0), BookingStatus.ACTIVE);
        ClientBookingDto otroDia = reservaDelSocio(5L, MANANA.plusDays(1).atTime(9, 0), BookingStatus.ACTIVE);
        ClientBookingDto cancelada = reservaDelSocio(6L, MANANA.atTime(19, 0), BookingStatus.CANCELLED);
        when(bookingDao.findByClient(SOCIO_ID)).thenReturn(List.of(otroDia, cancelada, suya));

        BookingFormData form = service.formData(SOCIO_ID, GIMNASIO_ID, MANANA, 1);

        // Todas salen bloqueadas menos la suya, que se ve como reservada
        assertTrue(form.slots().stream().filter(sl -> !sl.isMine()).allMatch(AvailableSlotDto::overLimit));
        assertEquals(1, form.slots().stream().filter(AvailableSlotDto::isMine).count());
        // Solo las suyas activas de ese día
        assertEquals(List.of(suya), form.dayBookings());
    }

    @Test
    void laHoraQueYaTieneReservadaSaleComoSuya() {
        when(facilityDao.getAll()).thenReturn(List.of(GIMNASIO));
        when(bookingDao.countUnusedPasses(SOCIO_ID)).thenReturn(Map.of("GYM", 3));
        when(courseDao.findByFacilityBetween(GIMNASIO_ID, MANANA, MANANA)).thenReturn(List.of());
        when(bookingDao.findActiveByFacilityBetween(eq(GIMNASIO_ID), any(), any())).thenReturn(List.of());
        when(bookingDao.findByClient(SOCIO_ID)).thenReturn(List.of(reservaDelSocio(4L, MANANA.atTime(10, 0), BookingStatus.ACTIVE)));

        List<AvailableSlotDto> slots = service.formData(SOCIO_ID, GIMNASIO_ID, MANANA, 1).slots();

        AvailableSlotDto diez = slots.stream().filter(sl -> sl.start().equals(LocalTime.of(10, 0))).findFirst().orElseThrow();
        assertTrue(diez.isMine());
        assertEquals(LocalTime.of(11, 0), diez.mineUntil());
        // Solo una franja a las 10:00: la suya sustituye a la libre
        assertEquals(1, slots.stream().filter(sl -> sl.start().equals(LocalTime.of(10, 0))).count());
    }

    @Test
    void conUnaHoraYaReservadaSeLePuedeAnadirOtraPeroNoDos() {
        when(facilityDao.getAll()).thenReturn(List.of(GIMNASIO));
        when(bookingDao.countUnusedPasses(SOCIO_ID)).thenReturn(Map.of("GYM", 3));
        when(courseDao.findByFacilityBetween(GIMNASIO_ID, MANANA, MANANA)).thenReturn(List.of());
        when(bookingDao.findActiveByFacilityBetween(eq(GIMNASIO_ID), any(), any())).thenReturn(List.of());
        when(bookingDao.findActiveOfClientByTypeStrictlyBetween(eq(SOCIO_ID), eq("GYM"), any(), any())).thenReturn(List.of(
                new ActiveBooking(4L, SOCIO_ID, "Socio " + SOCIO_ID, GIMNASIO_ID, MANANA.atTime(10, 0))));

        assertTrue(service.formData(SOCIO_ID, GIMNASIO_ID, MANANA, 1).slots().stream().noneMatch(AvailableSlotDto::overLimit));
        assertTrue(service.formData(SOCIO_ID, GIMNASIO_ID, MANANA, 2).slots().stream().allMatch(AvailableSlotDto::overLimit));
    }

    @Test
    void elSocioVeSusReservasSinTerminarInclusoLasCanceladasPorUnCurso() {
        ClientBookingDto pasada = reservaDelSocio(1L, AHORA.minusDays(1), BookingStatus.ACTIVE);
        ClientBookingDto canceladaPasada = reservaDelSocio(2L, AHORA.minusDays(2), BookingStatus.CANCELLED);
        ClientBookingDto cancelada = reservaDelSocio(3L, AHORA.plusDays(1), BookingStatus.CANCELLED);
        ClientBookingDto proxima = reservaDelSocio(4L, AHORA.plusHours(5), BookingStatus.ACTIVE);
        ClientBookingDto lejana = reservaDelSocio(5L, AHORA.plusDays(2), BookingStatus.ACTIVE);
        // findByClient las da de la más reciente a la más antigua
        when(bookingDao.findByClient(SOCIO_ID)).thenReturn(List.of(lejana, cancelada, proxima, pasada, canceladaPasada));

        // De la más cercana a la más lejana; las que ya han pasado no salen
        assertEquals(List.of(proxima, cancelada, lejana), service.listMine(SOCIO_ID));
    }

    private static ClientBookingDto reservaDelSocio(long id, LocalDateTime start, BookingStatus status) {
        return new ClientBookingDto(id, GIMNASIO_ID, "Gimnasio", BookType.INDIVIDUAL, start, status,
                status == BookingStatus.CANCELLED ? AHORA : null, null, null, List.of(), 1);
    }

    // --- Cancelar ---

    private static final long RESERVA_ID = 70L;
    private static final long TERCERO_ID = 22L;

    @Test
    void cancelarConMasDe12HorasDevuelveElUso() throws ApplicationException {
        stubCancelable(reserva(RESERVA_ID, SOCIO_ID, GIMNASIO_ID, INICIO, null));
        stubInstalacion(GIMNASIO);

        BookingCancellation result = service.cancel(SOCIO_ID, RESERVA_ID);

        assertEquals(new BookingCancellation(BookingCancellation.Outcome.CANCELLED, true, null), result);
        verify(bookingDao).lockFacility(GIMNASIO_ID);
        verify(bookingDao).cancelByClient(RESERVA_ID, AHORA, true);
        verify(auditLog).record(AuditActor.user(SOCIO_ID), AuditAction.BOOKING_CANCELLED, RESERVA_ID,
                AuditDetails.of("facility", GIMNASIO.name(), "start", INICIO, "hours", 1, "usesReturned", 1));
        verifyNoMoreInteractions(auditLog);
    }

    @Test
    void cancelarConMenosDe12HorasNoDevuelveElUso() throws ApplicationException {
        stubCancelable(reserva(RESERVA_ID, SOCIO_ID, GIMNASIO_ID, AHORA.plusHours(11), null));
        stubInstalacion(GIMNASIO);

        assertFalse(service.cancel(SOCIO_ID, RESERVA_ID).refunded());
        verify(bookingDao).cancelByClient(RESERVA_ID, AHORA, false);
    }

    @Test
    void justo12HorasAntesTodaviaDevuelveElUso() throws ApplicationException {
        stubCancelable(reserva(RESERVA_ID, SOCIO_ID, GIMNASIO_ID, AHORA.plusHours(12), null));
        stubInstalacion(GIMNASIO);

        assertTrue(service.cancel(SOCIO_ID, RESERVA_ID).refunded());
    }

    @Test
    void justoUnaHoraAntesTodaviaSePuedeCancelar() throws ApplicationException {
        stubCancelable(reserva(RESERVA_ID, SOCIO_ID, GIMNASIO_ID, AHORA.plusHours(1), null));
        stubInstalacion(GIMNASIO);

        service.cancel(SOCIO_ID, RESERVA_ID);
        verify(bookingDao).cancelByClient(RESERVA_ID, AHORA, false);
    }

    @Test
    void conMenosDeUnaHoraNoSePuedeCancelar() {
        stubCancelable(reserva(RESERVA_ID, SOCIO_ID, GIMNASIO_ID, AHORA.plusMinutes(59), null));

        assertError("booking.cancel.tooLate", () -> service.cancel(SOCIO_ID, RESERVA_ID));
        verify(bookingDao, never()).cancelByClient(anyLong(), any(), any(Boolean.class));
    }

    @Test
    void noSePuedeCancelarLaReservaDeOtroSocio() {
        stubCancelable(reserva(RESERVA_ID, COMPANERO_ID, GIMNASIO_ID, INICIO, null));

        assertError("booking.cancel.notFound", () -> service.cancel(SOCIO_ID, RESERVA_ID));
    }

    @Test
    void noSePuedeCancelarDosVeces() {
        stubCancelable(new CancellableBooking(RESERVA_ID, SOCIO_ID, GIMNASIO_ID, INICIO, 1, BookingStatus.CANCELLED,
                SOCIO_ID, null));

        assertError("booking.cancel.alreadyCancelled", () -> service.cancel(SOCIO_ID, RESERVA_ID));
    }

    @Test
    void laTerceraCancelacionEnUnaSemanaPenalizaUnaSemana() throws ApplicationException {
        stubCancelable(reserva(RESERVA_ID, SOCIO_ID, GIMNASIO_ID, INICIO, null));
        stubInstalacion(GIMNASIO);
        when(bookingDao.countCancelledByClientSince(SOCIO_ID, AHORA.minusDays(7))).thenReturn(3);

        BookingCancellation result = service.cancel(SOCIO_ID, RESERVA_ID);

        assertEquals(AHORA.plusDays(7), result.blockedUntil());
        verify(bookingDao).blockUntil(SOCIO_ID, AHORA.plusDays(7));
        verify(auditLog).record(AuditActor.SYSTEM, AuditAction.BOOKING_CANCELLATIONS_BLOCKED, SOCIO_ID,
                AuditDetails.of("clientId", SOCIO_ID, "cancellations", 3, "until", AHORA.plusDays(7)));
    }

    @Test
    void dosCancelacionesNoPenalizan() throws ApplicationException {
        stubCancelable(reserva(RESERVA_ID, SOCIO_ID, GIMNASIO_ID, INICIO, null));
        stubInstalacion(GIMNASIO);
        when(bookingDao.countCancelledByClientSince(SOCIO_ID, AHORA.minusDays(7))).thenReturn(2);

        assertNull(service.cancel(SOCIO_ID, RESERVA_ID).blockedUntil());
        verify(bookingDao, never()).blockUntil(anyLong(), any());
    }

    @Test
    void lasCancelacionesDeAntesDeAcabarLaPenalizacionNoCuentan() throws ApplicationException {
        stubCancelable(reserva(RESERVA_ID, SOCIO_ID, GIMNASIO_ID, INICIO, null));
        stubInstalacion(GIMNASIO);
        LocalDateTime finPenalizacion = AHORA.minusDays(2);
        when(bookingDao.findBlockedUntil(SOCIO_ID)).thenReturn(Optional.of(finPenalizacion));
        when(bookingDao.countCancelledByClientSince(SOCIO_ID, finPenalizacion)).thenReturn(1);

        assertNull(service.cancel(SOCIO_ID, RESERVA_ID).blockedUntil());
    }

    @Test
    void elSocioPenalizadoPuedeReservarPorSuCuenta() throws ApplicationException {
        stubInstalacion(GIMNASIO);
        stubSocioActivo();
        stubSinCursos(GIMNASIO_ID);
        stubReservasDeLaInstalacion(GIMNASIO_ID);
        stubBono(SOCIO_ID, "GYM", 50L);
        stubSinReservasCercanas(SOCIO_ID, "GYM");
        when(bookingDao.insert(50L, GIMNASIO_ID, INICIO, 1, SOCIO_ID)).thenReturn(9L);

        assertEquals(9L, service.book(SOCIO_ID, new NewBookingDto(GIMNASIO_ID, INICIO, List.of())));
        verify(bookingDao, never()).findBlockedUntil(SOCIO_ID);
    }

    @Test
    void elSocioPenalizadoNoPuedeCancelar() {
        stubCancelable(reserva(RESERVA_ID, SOCIO_ID, GIMNASIO_ID, INICIO, null));
        when(bookingDao.findBlockedUntil(SOCIO_ID)).thenReturn(Optional.of(AHORA.plusDays(3)));

        ValidationException e = assertError("booking.cancel.blocked", () -> service.cancel(SOCIO_ID, RESERVA_ID));
        assertEquals(List.of("05-11-2026 10:00"), List.of(e.getArgs()));
        verify(bookingDao, never()).cancelByClient(anyLong(), any(), any(Boolean.class));
        verify(bookingDao, never()).requestCancel(anyLong(), any());
    }

    @Test
    void cuandoAcabaLaPenalizacionVuelveAPoderCancelar() throws ApplicationException {
        stubCancelable(reserva(RESERVA_ID, SOCIO_ID, GIMNASIO_ID, INICIO, null));
        stubInstalacion(GIMNASIO);
        when(bookingDao.findBlockedUntil(SOCIO_ID)).thenReturn(Optional.of(AHORA));

        assertEquals(BookingCancellation.Outcome.CANCELLED, service.cancel(SOCIO_ID, RESERVA_ID).outcome());
        verify(bookingDao).cancelByClient(RESERVA_ID, AHORA, true);
    }

    // --- Cancelar en grupo (pádel: aforo mínimo 2) ---

    @Test
    void enGrupoSiElRestoLlegaAlAforoMinimoSeCancelaSoloLaSuya() throws ApplicationException {
        stubCancelable(reserva(RESERVA_ID, SOCIO_ID, PADEL_ID, INICIO, null));
        stubInstalacion(PADEL);
        stubGrupo(reserva(RESERVA_ID, SOCIO_ID, PADEL_ID, INICIO, null),
                reserva(71L, COMPANERO_ID, PADEL_ID, INICIO, null),
                reserva(72L, TERCERO_ID, PADEL_ID, INICIO, null));

        assertEquals(BookingCancellation.Outcome.CANCELLED, service.cancel(SOCIO_ID, RESERVA_ID).outcome());
        verify(bookingDao).cancelByClient(RESERVA_ID, AHORA, true);
        verify(bookingDao, never()).cancelByClient(eq(71L), any(), any(Boolean.class));
    }

    @Test
    void enGrupoSiElRestoNoLlegaAlAforoMinimoQuedaComoSolicitud() throws ApplicationException {
        stubCancelable(reserva(RESERVA_ID, SOCIO_ID, PADEL_ID, INICIO, null));
        stubInstalacion(PADEL);
        stubGrupo(reserva(RESERVA_ID, SOCIO_ID, PADEL_ID, INICIO, null),
                reserva(71L, COMPANERO_ID, PADEL_ID, INICIO, null));

        BookingCancellation result = service.cancel(SOCIO_ID, RESERVA_ID);

        assertEquals(BookingCancellation.Outcome.REQUESTED, result.outcome());
        verify(bookingDao).requestCancel(RESERVA_ID, AHORA);
        verify(bookingDao, never()).cancelByClient(anyLong(), any(), any(Boolean.class));
        verify(auditLog).record(AuditActor.user(SOCIO_ID), AuditAction.BOOKING_CANCEL_REQUESTED, RESERVA_ID,
                AuditDetails.of("facility", PADEL.name(), "start", INICIO, "hours", 1, "usesToReturn", 1));
        verifyNoMoreInteractions(auditLog);
    }

    @Test
    void laSolicitudDeCancelacionTambienCuentaParaLaPenalizacion() throws ApplicationException {
        stubCancelable(reserva(RESERVA_ID, SOCIO_ID, PADEL_ID, INICIO, null));
        stubInstalacion(PADEL);
        stubGrupo(reserva(RESERVA_ID, SOCIO_ID, PADEL_ID, INICIO, null),
                reserva(71L, COMPANERO_ID, PADEL_ID, INICIO, null));
        when(bookingDao.countCancelledByClientSince(SOCIO_ID, AHORA.minusDays(7))).thenReturn(3);

        BookingCancellation result = service.cancel(SOCIO_ID, RESERVA_ID);

        assertEquals(BookingCancellation.Outcome.REQUESTED, result.outcome());
        assertEquals(AHORA.plusDays(7), result.blockedUntil());
        verify(bookingDao).blockUntil(SOCIO_ID, AHORA.plusDays(7));
    }

    @Test
    void noSePuedePedirDosVecesLaCancelacion() {
        stubCancelable(reserva(RESERVA_ID, SOCIO_ID, PADEL_ID, INICIO, AHORA.minusHours(1)));

        assertError("booking.cancel.alreadyRequested", () -> service.cancel(SOCIO_ID, RESERVA_ID));
    }

    @Test
    void cuandoCancelaElUltimoDelGrupoSeCancelaLaDeTodos() throws ApplicationException {
        // El compañero lo pidió con más de 12 horas; el socio cancela con menos
        LocalDateTime inicio = AHORA.plusHours(5);
        stubCancelable(reserva(RESERVA_ID, SOCIO_ID, PADEL_ID, inicio, null));
        stubInstalacion(PADEL);
        stubGrupo(reserva(RESERVA_ID, SOCIO_ID, PADEL_ID, inicio, null),
                reserva(71L, COMPANERO_ID, PADEL_ID, inicio, inicio.minusHours(20)));

        BookingCancellation result = service.cancel(SOCIO_ID, RESERVA_ID);

        assertEquals(new BookingCancellation(BookingCancellation.Outcome.GROUP_CANCELLED, false, null), result);
        verify(bookingDao).cancelByClient(RESERVA_ID, AHORA, false);
        verify(bookingDao).cancelByClient(71L, AHORA, true);
        verify(bookingDao).countCancelledByClientSince(eq(COMPANERO_ID), any());
        verify(auditLog).record(AuditActor.user(SOCIO_ID), AuditAction.BOOKING_CANCELLED, RESERVA_ID,
                AuditDetails.of("facility", PADEL.name(), "start", inicio, "hours", 1, "usesReturned", 0));
        verify(auditLog).record(AuditActor.SYSTEM, AuditAction.BOOKING_CANCELLED_BY_GROUP, 71L,
                AuditDetails.of("clientId", COMPANERO_ID, "causedByBookingId", RESERVA_ID, "facility", PADEL.name(),
                        "start", inicio, "hours", 1, "usesReturned", 1));
        verifyNoMoreInteractions(auditLog);
    }

    // --- Utilidades ---

    private void stubCancelable(CancellableBooking booking) {
        when(bookingDao.findCancellable(booking.id())).thenReturn(Optional.of(booking));
    }

    private void stubGrupo(CancellableBooking... miembros) {
        when(bookingDao.findActiveGroup(PADEL_ID, miembros[0].start(), SOCIO_ID)).thenReturn(List.of(miembros));
    }

    private static CancellableBooking reserva(long id, long clientId, long facilityId, LocalDateTime inicio,
                                              LocalDateTime pedida) {
        return new CancellableBooking(id, clientId, facilityId, inicio, 1, BookingStatus.ACTIVE, SOCIO_ID, pedida);
    }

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

    /**
     * Reservas que pueden solaparse con una de 1 hora a las {@link #INICIO}: las que empiezan hasta 2 horas antes,
     * que es lo que puede durar una reserva.
     */
    private void stubReservasDeLaInstalacion(long facilityId, ActiveBooking... reservas) {
        stubReservasDeLaInstalacion(facilityId, 1, reservas);
    }

    private void stubReservasDeLaInstalacion(long facilityId, int hours, ActiveBooking... reservas) {
        when(bookingDao.findActiveByFacilityBetween(facilityId, INICIO.minusHours(2), INICIO.plusHours(hours)))
                .thenReturn(List.of(reservas));
    }

    private void stubBono(long clientId, String type, long passId) {
        when(bookingDao.findOldestPassIdWithUses(clientId, type)).thenReturn(Optional.of(passId));
    }

    /**
     * Reservas del socio de ese tipo alrededor de la nueva; la ventana exacta la fija el servicio y la regla las filtra.
     */
    private void stubReservasDelSocio(long clientId, String facilityType, ActiveBooking... reservas) {
        when(bookingDao.findActiveOfClientByTypeStrictlyBetween(eq(clientId), eq(facilityType), any(), any()))
                .thenReturn(List.of(reservas));
    }

    private void stubSinReservasCercanas(long clientId, String facilityType) {
        stubReservasDelSocio(clientId, facilityType);
    }

    private void verifyNoInsert() {
        verify(bookingDao, never()).insert(anyLong(), anyLong(), any(), anyInt(), anyLong());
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
