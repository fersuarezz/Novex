package giis.ips.service.booking;

import giis.ips.config.ClubHours;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.BookingMembersException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.audit.AuditAction;
import giis.ips.domain.model.audit.AuditActor;
import giis.ips.domain.model.audit.AuditDetails;
import giis.ips.domain.model.booking.ActiveBooking;
import giis.ips.domain.model.booking.AvailableSlotDto;
import giis.ips.domain.model.booking.BookingFormData;
import giis.ips.domain.model.booking.BookingStatus;
import giis.ips.domain.model.booking.CancellableBooking;
import giis.ips.domain.model.booking.CancellationPolicy;
import giis.ips.domain.model.booking.CancellationStatus;
import giis.ips.domain.model.booking.CancelledBookingDto;
import giis.ips.domain.model.booking.ClientBookingDto;
import giis.ips.domain.model.booking.MemberProblem;
import giis.ips.domain.model.booking.NewBookingDto;
import giis.ips.domain.model.course.Course;
import giis.ips.domain.model.course.CourseSchedule;
import giis.ips.domain.model.facility.BookType;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.service.audit.AuditLog;
import giis.ips.service.client.ClientDao;
import giis.ips.service.course.CourseDao;
import giis.ips.service.facility.FacilityDao;
import giis.ips.service.rental.RentalDao;
import giis.ips.service.repair.RepairOrderDao;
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
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingServiceImplMutationTest {

    // Lunes 2 de noviembre de 2026 a las 10:00
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 2, 10, 0);
    private static final Clock RELOJ = Clock.fixed(AHORA.atZone(ZoneId.systemDefault()).toInstant(),
            ZoneId.systemDefault());
    private static final LocalDate MANANA = AHORA.toLocalDate().plusDays(1);
    private static final LocalDateTime INICIO = MANANA.atTime(18, 0);

    private static final long GIMNASIO_ID = 5L;
    private static final long PADEL_ID = 6L;
    private static final long SOCIO_ID = 20L;
    private static final long CURSO_ID = 30L;

    private static final FacilityDto GIMNASIO = new FacilityDto(GIMNASIO_ID, "Gimnasio",
            new FacilityTypeDto("GYM", BookType.INDIVIDUAL), 2, null);

    @Mock private AuditLog auditLog;
    @Mock private BookingDao bookingDao;
    @Mock private FacilityDao facilityDao;
    @Mock private CourseDao courseDao;
    @Mock private ClientDao clientDao;
    @Mock private RentalDao rentalDao;
    @Mock private RepairOrderDao repairOrderDao;

    private BookingServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new BookingServiceImpl(bookingDao, facilityDao, courseDao, clientDao, rentalDao, repairOrderDao,
                new ClubHours(LocalTime.of(8, 0), LocalTime.of(22, 0)), RELOJ, auditLog, CancellationPolicy.DEFAULT);
    }

    // --- Cursos que no chocan ---

    @Test
    void soloChocanLosCursosQueTienenSesionEseDiaYSeSolapanEnHora() throws ApplicationException {
        when(facilityDao.getById(GIMNASIO_ID)).thenReturn(Optional.of(GIMNASIO));
        when(clientDao.existsActive(SOCIO_ID)).thenReturn(true);
        // Uno a las 10:00 (no se solapa con las 18:00) y otro a las 18:00 pero solo los lunes (mañana es martes)
        when(courseDao.findByFacilityBetween(GIMNASIO_ID, MANANA, MANANA)).thenReturn(List.of(
                curso(LocalTime.of(10, 0), EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.SATURDAY)),
                curso(LocalTime.of(18, 0), EnumSet.of(DayOfWeek.MONDAY))));
        when(bookingDao.findActiveByFacilityBetween(GIMNASIO_ID, INICIO.minusHours(2), INICIO.plusHours(1)))
                .thenReturn(List.of());
        when(bookingDao.findOldestPassIdWithUses(SOCIO_ID, "GYM")).thenReturn(Optional.of(50L));
        when(bookingDao.findActiveOfClientByTypeStrictlyBetween(eq(SOCIO_ID), eq("GYM"), any(), any()))
                .thenReturn(List.of());
        when(bookingDao.insert(50L, GIMNASIO_ID, INICIO, 1, SOCIO_ID)).thenReturn(9L);

        assertEquals(9L, service.book(SOCIO_ID, new NewBookingDto(GIMNASIO_ID, INICIO, List.of())));
    }

    // --- Límite de horas ---

    @Test
    void elAvisoDelLimiteDeHorasMuestraUnaReservaDelPeriodoQueSePasa() {
        when(facilityDao.getById(GIMNASIO_ID)).thenReturn(Optional.of(GIMNASIO));
        when(clientDao.existsActive(SOCIO_ID)).thenReturn(true);
        when(courseDao.findByFacilityBetween(GIMNASIO_ID, MANANA, MANANA)).thenReturn(List.of());
        when(bookingDao.findActiveByFacilityBetween(GIMNASIO_ID, INICIO.minusHours(2), INICIO.plusHours(1)))
                .thenReturn(List.of());
        when(bookingDao.findOldestPassIdWithUses(SOCIO_ID, "GYM")).thenReturn(Optional.of(50L));
        // La primera es de hace tres días: no cae en ningún periodo de 24 horas con la nueva
        when(bookingDao.findActiveOfClientByTypeStrictlyBetween(eq(SOCIO_ID), eq("GYM"), any(), any())).thenReturn(List.of(
                new ActiveBooking(4L, SOCIO_ID, "Socio", GIMNASIO_ID, INICIO.minusDays(3), 1, "Lejana"),
                new ActiveBooking(3L, SOCIO_ID, "Socio", GIMNASIO_ID, INICIO.minusHours(23), 2, null)));

        BookingMembersException e = assertThrows(BookingMembersException.class,
                () -> service.book(SOCIO_ID, new NewBookingDto(GIMNASIO_ID, INICIO, List.of())));

        assertEquals(List.of(new MemberProblem(null, "hoursLimit",
                List.of("Gimnasio", "02-11-2026", LocalTime.of(19, 0), 2))), e.getProblems());
    }

    // --- Formulario ---

    @Test
    void elFormularioSoloMuestraComoSuyasLasReservasDeLaInstalacionYLasOrdenaPorHora() {
        when(facilityDao.getAll()).thenReturn(List.of(GIMNASIO));
        when(bookingDao.countUnusedPasses(SOCIO_ID)).thenReturn(Map.of("GYM", 3));
        when(courseDao.findByFacilityBetween(GIMNASIO_ID, MANANA, MANANA)).thenReturn(List.of());
        when(bookingDao.findActiveByFacilityBetween(eq(GIMNASIO_ID), any(), any())).thenReturn(List.of());
        ClientBookingDto enElGimnasio = reservaDelSocio(4L, GIMNASIO_ID, MANANA.atTime(10, 0));
        ClientBookingDto enOtraInstalacion = reservaDelSocio(5L, PADEL_ID, MANANA.atTime(9, 0));
        when(bookingDao.findByClient(SOCIO_ID)).thenReturn(List.of(enOtraInstalacion, enElGimnasio));

        BookingFormData form = service.formData(SOCIO_ID, GIMNASIO_ID, MANANA, 1);

        // Las dos se listan como reservas del día, pero solo la del gimnasio ocupa su franja
        assertEquals(List.of(enOtraInstalacion, enElGimnasio), form.dayBookings());
        List<AvailableSlotDto> suyas = form.slots().stream().filter(AvailableSlotDto::isMine).toList();
        assertEquals(List.of(AvailableSlotDto.mine(LocalTime.of(10, 0), LocalTime.of(11, 0))), suyas);
        assertEquals(form.slots().stream().sorted(Comparator.comparing(AvailableSlotDto::start)).toList(),
                form.slots());
        assertEquals(LocalTime.of(9, 0), form.slots().get(1).start());
        assertEquals(false, form.slots().get(1).isMine());
    }

    // --- Cancelaciones y penalización ---

    @Test
    void elEstadoDeLasCancelacionesDependeDeSiEstaPenalizadoYDeDesdeCuandoCuentan() {
        // Penalizado: no cuenta nada y se informa hasta cuándo
        LocalDateTime hasta = AHORA.plusDays(3);
        when(bookingDao.findBlockedUntil(SOCIO_ID)).thenReturn(Optional.of(hasta));
        assertEquals(new CancellationStatus(0, hasta, CancellationPolicy.DEFAULT), service.cancellationStatus(SOCIO_ID));
        verify(bookingDao, never()).countCancelledByClientSince(anyLong(), any());

        // Penalización ya acabada dentro de la ventana: solo cuentan las posteriores a ella
        LocalDateTime acabada = AHORA.minusDays(2);
        when(bookingDao.findBlockedUntil(SOCIO_ID)).thenReturn(Optional.of(acabada));
        when(bookingDao.countCancelledByClientSince(SOCIO_ID, acabada)).thenReturn(2);
        assertEquals(new CancellationStatus(2, null, CancellationPolicy.DEFAULT), service.cancellationStatus(SOCIO_ID));

        // Sin penalización: cuenta la ventana entera
        when(bookingDao.findBlockedUntil(SOCIO_ID)).thenReturn(Optional.empty());
        when(bookingDao.countCancelledByClientSince(SOCIO_ID, AHORA.minusDays(7))).thenReturn(1);
        assertEquals(new CancellationStatus(1, null, CancellationPolicy.DEFAULT), service.cancellationStatus(SOCIO_ID));
    }

    @Test
    void siLaInstalacionDeLaReservaYaNoExisteNoSePuedeCancelar() {
        when(bookingDao.findCancellable(70L)).thenReturn(Optional.of(new CancellableBooking(70L, SOCIO_ID,
                GIMNASIO_ID, INICIO, 1, BookingStatus.ACTIVE, SOCIO_ID, null)));
        when(facilityDao.getById(GIMNASIO_ID)).thenReturn(Optional.empty());

        ValidationException e = assertThrows(ValidationException.class, () -> service.cancel(SOCIO_ID, 70L));
        assertEquals("booking.facilityNotFound", e.getKey());
    }

    @Test
    void sinInstalacionNoHayHorasLibres() {
        when(facilityDao.getById(99L)).thenReturn(Optional.empty());

        ValidationException e = assertThrows(ValidationException.class, () -> service.availableSlots(99L, MANANA, 1));
        assertEquals("booking.facilityNotFound", e.getKey());
    }

    // --- Cursos ---

    @Test
    void unCursoNoCancelaLasReservasQueYaHanTerminado() {
        // Hoy es lunes a las 10:00; la sesión de hoy es a las 08:00 y la del lunes siguiente también
        CourseSchedule horario = new CourseSchedule(AHORA.toLocalDate(), AHORA.toLocalDate().plusDays(7),
                LocalTime.of(8, 0), 60, EnumSet.of(DayOfWeek.MONDAY));
        ActiveBooking terminada = new ActiveBooking(1L, SOCIO_ID, "Socio", GIMNASIO_ID, AHORA.toLocalDate().atTime(8, 0));
        ActiveBooking futura = new ActiveBooking(2L, SOCIO_ID, "Socio", GIMNASIO_ID,
                AHORA.toLocalDate().plusDays(7).atTime(8, 0));
        when(bookingDao.findActiveByFacilityBetween(eq(GIMNASIO_ID), any(), any())).thenReturn(List.of(terminada, futura));
        when(facilityDao.getById(GIMNASIO_ID)).thenReturn(Optional.of(GIMNASIO));

        List<CancelledBookingDto> cancelled = service.cancelForCourse(CURSO_ID, GIMNASIO_ID, horario);

        assertEquals(List.of(new CancelledBookingDto("Socio", "Gimnasio", futura.start())), cancelled);
        verify(bookingDao).cancelByCourse(List.of(2L), CURSO_ID);
        verify(auditLog).record(eq(AuditActor.SYSTEM), eq(AuditAction.BOOKING_CANCELLED_BY_COURSE), eq(2L), any(AuditDetails.class));
        verify(bookingDao, never()).cancelByCourse(eq(List.of(1L, 2L)), anyLong());
    }

    private static ClientBookingDto reservaDelSocio(long id, long facilityId, LocalDateTime start) {
        return new ClientBookingDto(id, facilityId, "Instalación " + facilityId, BookType.INDIVIDUAL, start,
                BookingStatus.ACTIVE, null, null, null, List.of(), 1);
    }

    private static Course curso(LocalTime inicio, EnumSet<DayOfWeek> dias) {
        return new Course(CURSO_ID, "Spinning", new CourseSchedule(MANANA.minusDays(7), MANANA.plusDays(7), inicio, 60,
                dias), 10, GIMNASIO_ID, null);
    }
}
