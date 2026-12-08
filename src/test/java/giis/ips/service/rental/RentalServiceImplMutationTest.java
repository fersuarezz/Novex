package giis.ips.service.rental;

import giis.ips.config.ClubHours;
import giis.ips.config.RentalFees;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.audit.AuditAction;
import giis.ips.domain.model.audit.AuditActor;
import giis.ips.domain.model.audit.AuditDetails;
import giis.ips.domain.model.booking.ActiveBooking;
import giis.ips.domain.model.booking.CancellationPolicy;
import giis.ips.domain.model.facility.BookType;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.rental.NewRentalDto;
import giis.ips.domain.model.rental.RentalDto;
import giis.ips.domain.model.rental.RentalStatus;
import giis.ips.service.audit.AuditLog;
import giis.ips.service.booking.BookingDao;
import giis.ips.service.course.CourseDao;
import giis.ips.service.facility.FacilityDao;
import giis.ips.service.payment.PaymentDao;
import giis.ips.service.repair.RepairOrderDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RentalServiceImplMutationTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 23, 10, 0);
    private static final Clock RELOJ = Clock.fixed(AHORA.atZone(ZoneId.systemDefault()).toInstant(),
            ZoneId.systemDefault());
    private static final LocalDate HOY = AHORA.toLocalDate();
    private static final LocalDate MANANA = HOY.plusDays(1);
    private static final long PADEL_ID = 6L;
    private static final long ALQUILER_ID = 50L;
    private static final FacilityDto PADEL = new FacilityDto(PADEL_ID, "Pistas de Pádel",
            new FacilityTypeDto("COURT", BookType.COLLECTIVE), 4, null, 2);
    private static final RentalFees TARIFAS = new RentalFees(new BigDecimal("480.00"), new BigDecimal("500.00"),
            new BigDecimal("3.00"));

    @Mock private AuditLog auditLog;
    @Mock private RentalDao rentalDao;
    @Mock private CompanyDao companyDao;
    @Mock private BookingDao bookingDao;
    @Mock private CourseDao courseDao;
    @Mock private RepairOrderDao repairOrderDao;
    @Mock private FacilityDao facilityDao;
    @Mock private PaymentDao paymentDao;

    private RentalServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new RentalServiceImpl(rentalDao, companyDao, bookingDao, courseDao, repairOrderDao, facilityDao,
                paymentDao, TARIFAS, CancellationPolicy.DEFAULT, new ClubHours(LocalTime.of(8, 0), LocalTime.of(22, 0)),
                RELOJ, auditLog);
    }

    @Test
    void alquilarAuditaElAlquilerYCadaReservaCancelada() throws ApplicationException {
        when(facilityDao.getById(PADEL_ID)).thenReturn(Optional.of(PADEL));
        when(bookingDao.findActiveByFacilityBetween(PADEL_ID, MANANA.atStartOfDay(), MANANA.plusDays(1).atStartOfDay()))
                .thenReturn(List.of(new ActiveBooking(1L, 101L, "Lucas", PADEL_ID, MANANA.atTime(10, 0), 1, "Pádel"),
                        new ActiveBooking(2L, 102L, "Paula", PADEL_ID, MANANA.atTime(12, 0), 2, "Pádel")));
        when(companyDao.insert("Norte", "n@norte.es", "B1")).thenReturn(30L);
        when(paymentDao.addPayment(new BigDecimal("986.00"))).thenReturn(40L);
        when(rentalDao.insert(anyLong(), any(), anyLong(), any(), anyLong())).thenReturn(ALQUILER_ID);
        RentalDto creado = alquiler(HOY.minusDays(1), null);
        when(rentalDao.findById(ALQUILER_ID)).thenReturn(Optional.of(creado));

        assertEquals(creado, service.rent(NewRentalDto.forNewCompany(PADEL_ID, MANANA, "Norte", "n@norte.es", "B1")));

        verify(auditLog).record(AuditActor.CURRENT_USER, AuditAction.RENTAL_CREATED, ALQUILER_ID, AuditDetails.of(
                "facility", "Pistas de Pádel", "company", "Norte", "rentalDate", MANANA,
                "price", new BigDecimal("480.00"), "usesCharge", new BigDecimal("6.00"),
                "deposit", new BigDecimal("500.00"), "total", new BigDecimal("986.00"), "cancelledBookings", 2));
        verify(auditLog).record(AuditActor.SYSTEM, AuditAction.BOOKING_CANCELLED_BY_RENTAL, 1L, AuditDetails.of(
                "rentalId", ALQUILER_ID, "clientId", 101L, "client", "Lucas", "facility", "Pistas de Pádel",
                "start", MANANA.atTime(10, 0), "hours", 1,
                "usesReturned", CancellationPolicy.DEFAULT.clubReturnedUses()));
        verify(auditLog).record(AuditActor.SYSTEM, AuditAction.BOOKING_CANCELLED_BY_RENTAL, 2L, AuditDetails.of(
                "rentalId", ALQUILER_ID, "clientId", 102L, "client", "Paula", "facility", "Pistas de Pádel",
                "start", MANANA.atTime(12, 0), "hours", 2,
                "usesReturned", CancellationPolicy.DEFAULT.clubReturnedUses()));
    }

    @Test
    void siElAlquilerRecienCreadoDesapareceEsUnErrorInterno() {
        when(facilityDao.getById(PADEL_ID)).thenReturn(Optional.of(PADEL));
        when(companyDao.findById(30L)).thenReturn(Optional.of(
                new giis.ips.domain.model.rental.CompanyDto(30L, "Norte", "n@norte.es", "B1")));
        when(rentalDao.insert(anyLong(), any(), anyLong(), any(), anyLong())).thenReturn(ALQUILER_ID);
        when(rentalDao.findById(ALQUILER_ID)).thenReturn(Optional.empty());

        assertThrows(IllegalStateException.class, () -> service.rent(NewRentalDto.forCompany(PADEL_ID, MANANA, 30L)));
    }

    @Test
    void laFianzaSeAuditaYSiDesapareceEsUnErrorInterno() throws ApplicationException {
        RentalDto pendiente = alquiler(HOY.minusDays(1), null);
        when(rentalDao.findById(ALQUILER_ID)).thenReturn(Optional.of(pendiente), Optional.empty());
        when(rentalDao.resolveDeposit(ALQUILER_ID, new BigDecimal("0.55"), AHORA)).thenReturn(true);

        // 499.45 devuelto: dos decimales significativos es válido
        assertThrows(IllegalStateException.class, () -> service.resolveDeposit(ALQUILER_ID, new BigDecimal("499.45")));

        verify(auditLog).record(AuditActor.CURRENT_USER, AuditAction.RENTAL_DEPOSIT_RESOLVED, ALQUILER_ID,
                AuditDetails.of("facility", "Pistas de Pádel", "company", "Norte", "rentalDate", HOY.minusDays(1),
                        "deposit", new BigDecimal("500.00"), "depositReturned", new BigDecimal("499.45"),
                        "deduction", new BigDecimal("0.55")));
    }

    @Test
    void losDatosDeLaEmpresaAdmitenExactamenteSuLongitudMaxima() {
        // Justo en el límite se acepta (falla después, al no existir la instalación)
        when(facilityDao.getById(PADEL_ID)).thenReturn(Optional.empty());

        assertEquals("rental.facilityNotFound", errorKey(150, 255, 16));
        assertEquals("rental.fieldTooLong", errorKey(151, 1, 1));
        assertEquals("rental.fieldTooLong", errorKey(1, 256, 1));
        assertEquals("rental.fieldTooLong", errorKey(1, 1, 17));
    }

    @Test
    void listarLosAlquileresDevuelveLosGuardados() {
        List<RentalDto> alquileres = List.of(alquiler(MANANA, null));
        when(rentalDao.findAll()).thenReturn(alquileres);

        assertEquals(alquileres, service.listRentals());
    }

    private String errorKey(int name, int email, int cif) {
        return assertThrows(ValidationException.class, () -> service.rent(NewRentalDto.forNewCompany(PADEL_ID, MANANA,
                "N".repeat(name), "e".repeat(email), "B".repeat(cif)))).getKey();
    }

    private static RentalDto alquiler(LocalDate date, BigDecimal deduction) {
        return new RentalDto(ALQUILER_ID, date, PADEL_ID, "Pistas de Pádel", "Norte", "n@norte.es", "B1",
                new BigDecimal("480.00"), new BigDecimal("0.00"), new BigDecimal("500.00"), deduction,
                deduction == null ? null : AHORA, RentalStatus.ACTIVE, null, null, date.minusDays(5).atTime(9, 0));
    }
}
