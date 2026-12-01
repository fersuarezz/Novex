package giis.ips.service.rental;

import giis.ips.domain.model.audit.AuditDetails;
import giis.ips.domain.model.audit.AuditActor;
import giis.ips.domain.model.audit.AuditAction;
import giis.ips.service.audit.AuditLog;
import giis.ips.config.ClubHours;
import giis.ips.config.RentalFees;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.booking.ActiveBooking;
import giis.ips.domain.model.booking.CancellationPolicy;
import giis.ips.domain.model.course.Course;
import giis.ips.domain.model.course.CourseSchedule;
import giis.ips.domain.model.facility.BookType;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.rental.CompanyDto;
import giis.ips.domain.model.rental.NewRentalDto;
import giis.ips.domain.model.rental.RentalDto;
import giis.ips.domain.model.rental.RentalQuoteDto;
import giis.ips.domain.model.rental.RentalStatus;
import giis.ips.domain.model.repair.RepairOrderDto;
import giis.ips.service.booking.BookingDao;
import giis.ips.service.course.CourseDao;
import giis.ips.service.facility.FacilityDao;
import giis.ips.service.payment.PaymentDao;
import giis.ips.service.repair.RepairOrderDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RentalServiceImplTest {

    // Lunes 23 de noviembre de 2026 a las 10:00
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 23, 10, 0);
    private static final Clock RELOJ = Clock.fixed(AHORA.atZone(ZoneId.systemDefault()).toInstant(),
            ZoneId.systemDefault());
    private static final LocalDate HOY = AHORA.toLocalDate();
    private static final LocalDate MANANA = HOY.plusDays(1);
    private static final LocalDate DOMINGO = LocalDate.of(2026, 11, 29);

    private static final long PADEL_ID = 6L;
    private static final long RECEPCION_ID = 7L;
    private static final long PAGO_ID = 40L;
    private static final long ALQUILER_ID = 50L;
    private static final long EMPRESA_ID = 30L;

    private static final FacilityDto PADEL = new FacilityDto(PADEL_ID, "Pistas de Pádel",
            new FacilityTypeDto("COURT", BookType.COLLECTIVE), 4, null, 2);
    private static final FacilityDto RECEPCION = new FacilityDto(RECEPCION_ID, "Recepción",
            new FacilityTypeDto("NON_BOOKABLE", BookType.NONE), 10, null);

    private static final RentalFees TARIFAS = new RentalFees(new BigDecimal("480.00"), new BigDecimal("500.00"),
            new BigDecimal("3.00"));

    @Mock private AuditLog auditLog;
    @Mock
    private RentalDao rentalDao;

    @Mock
    private CompanyDao companyDao;

    @Mock
    private BookingDao bookingDao;

    @Mock
    private CourseDao courseDao;

    @Mock
    private RepairOrderDao repairOrderDao;

    @Mock
    private FacilityDao facilityDao;

    @Mock
    private PaymentDao paymentDao;

    private RentalServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new RentalServiceImpl(rentalDao, companyDao, bookingDao, courseDao, repairOrderDao, facilityDao,
                paymentDao, TARIFAS, CancellationPolicy.DEFAULT, new ClubHours(LocalTime.of(8, 0), LocalTime.of(22, 0)), RELOJ,
                auditLog);
    }

    // --- Qué se puede alquilar ---

    @Test
    void soloSeAlquilanLasInstalacionesReservables() {
        when(facilityDao.getAll()).thenReturn(List.of(PADEL, RECEPCION));

        assertEquals(List.of(PADEL), service.listRentableFacilities());
    }

    @Test
    void elPrimerDiaQueSePuedeAlquilarEsManana() {
        assertEquals(MANANA, service.firstRentableDate());
    }

    // --- Presupuesto ---

    @Test
    void sinReservasDeSociosSePagaElAlquilerYLaFianza() throws ApplicationException {
        stubDiaLibre(PADEL, MANANA);

        RentalQuoteDto presupuesto = service.quote(PADEL_ID, MANANA);

        assertEquals(new RentalQuoteDto(new BigDecimal("480.00"), 0, new BigDecimal("3.00"), new BigDecimal("0.00"),
                new BigDecimal("500.00")), presupuesto);
        assertEquals(new BigDecimal("480.00"), presupuesto.rentalTotal());
        assertEquals(new BigDecimal("980.00"), presupuesto.total());
    }

    @Test
    void cadaReservaDeSocioDeEseDiaSePagaAPrecioDeUsoIndividual() throws ApplicationException {
        // Un grupo de 3 a las 10 y otro de 2 a las 18: cada socio tiene su reserva y gastó su uso
        stubDiaLibre(PADEL, MANANA, reserva(1, "Lucas", MANANA.atTime(10, 0)), reserva(2, "Paula", MANANA.atTime(10, 0)),
                reserva(3, "Lucía", MANANA.atTime(10, 0)), reserva(4, "Mateo", MANANA.atTime(18, 0)),
                reserva(5, "Rosa", MANANA.atTime(18, 0)));

        RentalQuoteDto presupuesto = service.quote(PADEL_ID, MANANA);

        assertEquals(5, presupuesto.affectedBookings());
        assertEquals(new BigDecimal("15.00"), presupuesto.usesCharge());
        assertEquals(new BigDecimal("495.00"), presupuesto.rentalTotal());
        assertEquals(new BigDecimal("995.00"), presupuesto.total());
    }

    @Test
    void noSeAlquilaUnaInstalacionQueNoExiste() {
        when(facilityDao.getById(99L)).thenReturn(Optional.empty());

        assertError("rental.facilityNotFound", () -> service.quote(99L, MANANA));
    }

    @Test
    void noSeAlquilaUnaInstalacionNoReservable() {
        when(facilityDao.getById(RECEPCION_ID)).thenReturn(Optional.of(RECEPCION));

        assertError("rental.notRentable", () -> service.quote(RECEPCION_ID, MANANA));
    }

    @Test
    void hayQueIndicarElDia() {
        when(facilityDao.getById(PADEL_ID)).thenReturn(Optional.of(PADEL));

        assertError("rental.dateRequired", () -> service.quote(PADEL_ID, null));
    }

    @Test
    void noSeAlquilaNiHoyNiUnDiaPasado() {
        when(facilityDao.getById(PADEL_ID)).thenReturn(Optional.of(PADEL));

        assertError("rental.tooSoon", () -> service.quote(PADEL_ID, HOY));
        assertError("rental.tooSoon", () -> service.quote(PADEL_ID, HOY.minusDays(3)));
    }

    @Test
    void noSeAlquilaUnDiaQueElClubCierra() {
        when(facilityDao.getById(PADEL_ID)).thenReturn(Optional.of(PADEL));

        assertError("rental.clubClosed", () -> service.quote(PADEL_ID, DOMINGO));
    }

    @Test
    void elDiaSeCompruebaSinElegirInstalacion() {
        assertDoesNotThrow(() -> service.checkDate(MANANA));
        assertError("rental.clubClosed", () -> service.checkDate(DOMINGO));
        assertError("rental.tooSoon", () -> service.checkDate(HOY));
        assertError("rental.dateRequired", () -> service.checkDate(null));
        verifyNoInteractions(facilityDao, rentalDao, bookingDao);
    }

    @Test
    void noHayLimiteDeAntelacion() throws ApplicationException {
        LocalDate dentroDeUnAno = LocalDate.of(2027, 11, 23); // martes
        stubDiaLibre(PADEL, dentroDeUnAno);

        assertEquals(0, service.quote(PADEL_ID, dentroDeUnAno).affectedBookings());
    }

    @Test
    void noSePuedenAlquilarDosEmpresasElMismoDia() {
        when(facilityDao.getById(PADEL_ID)).thenReturn(Optional.of(PADEL));
        when(rentalDao.existsActiveOn(PADEL_ID, MANANA)).thenReturn(true);

        ValidationException e = assertThrows(ValidationException.class, () -> service.quote(PADEL_ID, MANANA));
        assertEquals("rental.alreadyRented", e.getKey());
        assertArrayEquals(new Object[]{MANANA}, e.getArgs());
    }

    @Test
    void noSeAlquilaUnDiaConSesionDeUnCurso() {
        when(facilityDao.getById(PADEL_ID)).thenReturn(Optional.of(PADEL));
        // Pádel adultos: martes y jueves de noviembre y diciembre; mañana es martes
        when(courseDao.findByFacilityBetween(PADEL_ID, MANANA, MANANA)).thenReturn(List.of(
                curso("Pádel adultos", EnumSet.of(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY))));

        ValidationException e = assertThrows(ValidationException.class, () -> service.quote(PADEL_ID, MANANA));
        assertEquals("rental.courseClash", e.getKey());
        assertArrayEquals(new Object[]{"Pádel adultos", MANANA}, e.getArgs());
    }

    @Test
    void unCursoQueNoTieneSesionEseDiaNoImpideAlquilar() throws ApplicationException {
        when(facilityDao.getById(PADEL_ID)).thenReturn(Optional.of(PADEL));
        when(courseDao.findByFacilityBetween(PADEL_ID, MANANA, MANANA)).thenReturn(List.of(
                curso("Pádel infantil", EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY))));
        stubReservas(PADEL, MANANA);

        assertEquals(0, service.quote(PADEL_ID, MANANA).affectedBookings());
    }

    @Test
    void noSeAlquilaUnDiaConUnaOrdenDeReparacion() {
        when(facilityDao.getById(PADEL_ID)).thenReturn(Optional.of(PADEL));
        when(repairOrderDao.findBlockingOn(PADEL_ID, MANANA)).thenReturn(List.of(new RepairOrderDto(7L, 3L, PADEL_ID,
                9L, "Cambiar la red", 4, AHORA, MANANA.atTime(10, 0), MANANA.atTime(14, 0), null, null)));

        ValidationException e = assertThrows(ValidationException.class, () -> service.quote(PADEL_ID, MANANA));
        assertEquals("rental.underRepair", e.getKey());
        assertArrayEquals(new Object[]{MANANA}, e.getArgs());
    }

    // --- Alquilar ---

    @Test
    void alquilarCancelaLasReservasDeEseDiaYRegistraElPago() throws ApplicationException {
        stubDiaLibre(PADEL, MANANA, reserva(1, "Lucas Fernández", MANANA.atTime(10, 0)),
                reserva(2, "Paula Iglesias", MANANA.atTime(10, 0)));
        when(companyDao.insert("Deportes Norte S.L.", "info@norte.es", "B12345678")).thenReturn(EMPRESA_ID);
        when(paymentDao.addPayment(new BigDecimal("986.00"))).thenReturn(PAGO_ID);
        RentalQuoteDto presupuesto = new RentalQuoteDto(new BigDecimal("480.00"), 2, new BigDecimal("3.00"),
                new BigDecimal("6.00"), new BigDecimal("500.00"));
        when(rentalDao.insert(PADEL_ID, MANANA, EMPRESA_ID, presupuesto, PAGO_ID)).thenReturn(ALQUILER_ID);
        RentalDto creado = alquiler(MANANA, null);
        when(rentalDao.findById(ALQUILER_ID)).thenReturn(Optional.of(creado));

        RentalDto resultado = service.rent(NewRentalDto.forNewCompany(PADEL_ID, MANANA, "  Deportes Norte S.L. ",
                " info@norte.es", "B12345678 "));

        assertEquals(creado, resultado);
        // Se bloquea la instalación antes de comprobar el día, y las reservas se cancelan con el alquiler ya guardado
        InOrder orden = inOrder(bookingDao, rentalDao, companyDao);
        orden.verify(bookingDao).lockFacility(PADEL_ID);
        orden.verify(rentalDao).existsActiveOn(PADEL_ID, MANANA);
        orden.verify(companyDao).insert("Deportes Norte S.L.", "info@norte.es", "B12345678");
        orden.verify(rentalDao).insert(PADEL_ID, MANANA, EMPRESA_ID, presupuesto, PAGO_ID);
        orden.verify(bookingDao).cancelByRental(List.of(1L, 2L), ALQUILER_ID);
    }

    @Test
    void sinReservasNoSeCancelaNinguna() throws ApplicationException {
        stubDiaLibre(PADEL, MANANA);
        when(paymentDao.addPayment(new BigDecimal("980.00"))).thenReturn(PAGO_ID);
        when(rentalDao.insert(anyLong(), any(), anyLong(), any(), anyLong())).thenReturn(ALQUILER_ID);
        when(rentalDao.findById(ALQUILER_ID)).thenReturn(Optional.of(alquiler(MANANA, null)));

        service.rent(empresa(MANANA));

        verify(bookingDao).cancelByRental(List.of(), ALQUILER_ID);
    }

    @Test
    void conUnaEmpresaHabitualNoSeDaDeAltaOtra() throws ApplicationException {
        when(companyDao.findById(EMPRESA_ID)).thenReturn(Optional.of(
                new CompanyDto(EMPRESA_ID, "Deportes Norte S.L.", "info@norte.es", "B12345678")));
        stubDiaLibre(PADEL, MANANA);
        when(paymentDao.addPayment(new BigDecimal("980.00"))).thenReturn(PAGO_ID);
        when(rentalDao.insert(eq(PADEL_ID), eq(MANANA), eq(EMPRESA_ID), any(), eq(PAGO_ID))).thenReturn(ALQUILER_ID);
        when(rentalDao.findById(ALQUILER_ID)).thenReturn(Optional.of(alquiler(MANANA, null)));

        service.rent(NewRentalDto.forCompany(PADEL_ID, MANANA, EMPRESA_ID));

        verify(companyDao, never()).existsByCif(any());
        verify(companyDao, never()).insert(any(), any(), any());
    }

    @Test
    void noSeAlquilaParaUnaEmpresaHabitualQueNoExiste() {
        when(companyDao.findById(EMPRESA_ID)).thenReturn(Optional.empty());

        assertError("rental.companyNotFound", () -> service.rent(NewRentalDto.forCompany(PADEL_ID, MANANA, EMPRESA_ID)));
        verifyNoInteractions(rentalDao, paymentDao);
    }

    @Test
    void unaEmpresaNuevaNoPuedeTenerElCifDeUnaHabitual() {
        when(companyDao.existsByCif("B12345678")).thenReturn(true);

        ValidationException e = assertThrows(ValidationException.class, () -> service.rent(empresa(MANANA)));
        assertEquals("rental.companyCifExists", e.getKey());
        assertArrayEquals(new Object[]{"B12345678"}, e.getArgs());
        verify(companyDao, never()).insert(any(), any(), any());
        verifyNoInteractions(rentalDao, paymentDao);
    }

    @Test
    void hayQueIndicarLosDatosDeLaEmpresaNueva() {
        assertError("rental.companyNameRequired",
                () -> service.rent(NewRentalDto.forNewCompany(PADEL_ID, MANANA, " ", "info@norte.es", "B12345678")));
        assertError("rental.companyEmailRequired",
                () -> service.rent(NewRentalDto.forNewCompany(PADEL_ID, MANANA, "Norte", null, "B12345678")));
        assertError("rental.companyCifRequired",
                () -> service.rent(NewRentalDto.forNewCompany(PADEL_ID, MANANA, "Norte", "info@norte.es", "")));
        verifyNoInteractions(rentalDao, paymentDao, companyDao);
    }

    @Test
    void losDatosDeLaEmpresaNoPuedenPasarDeLoQueCabeEnLaBaseDeDatos() {
        assertError("rental.fieldTooLong", () -> service.rent(
                NewRentalDto.forNewCompany(PADEL_ID, MANANA, "Norte", "info@norte.es", "B".repeat(17))));
    }

    @Test
    void siNoSePuedeAlquilarNoSePagaNiSeCancelaNada() {
        when(facilityDao.getById(PADEL_ID)).thenReturn(Optional.of(PADEL));
        when(rentalDao.existsActiveOn(PADEL_ID, MANANA)).thenReturn(true);

        assertError("rental.alreadyRented", () -> service.rent(empresa(MANANA)));
        verifyNoInteractions(paymentDao);
        verify(companyDao, never()).insert(any(), any(), any());
        verify(rentalDao, never()).insert(anyLong(), any(), anyLong(), any(), anyLong());
        verify(bookingDao, never()).cancelByRental(any(), anyLong());
    }

    @Test
    void lasEmpresasHabitualesSonLasGuardadas() {
        List<CompanyDto> empresas = List.of(new CompanyDto(EMPRESA_ID, "Deportes Norte S.L.", "info@norte.es", "B12345678"));
        when(companyDao.findAll()).thenReturn(empresas);

        assertEquals(empresas, service.listCompanies());
    }

    // --- Fianza ---

    @Test
    void siSeDevuelveTodaLaFianzaNoSeDescuentaNada() throws ApplicationException {
        RentalDto pendiente = alquiler(HOY.minusDays(1), null);
        RentalDto revisado = alquiler(HOY.minusDays(1), new BigDecimal("0.00"));
        when(rentalDao.findById(ALQUILER_ID)).thenReturn(Optional.of(pendiente), Optional.of(revisado));
        when(rentalDao.resolveDeposit(ALQUILER_ID, new BigDecimal("0.00"), AHORA)).thenReturn(true);

        RentalDto resultado = service.resolveDeposit(ALQUILER_ID, new BigDecimal("500.00"));

        assertEquals(new BigDecimal("500.00"), resultado.depositReturned());
    }

    @Test
    void seDescuentaLoQueNoSeDevuelve() throws ApplicationException {
        when(rentalDao.findById(ALQUILER_ID)).thenReturn(Optional.of(alquiler(HOY.minusDays(1), null)),
                Optional.of(alquiler(HOY.minusDays(1), new BigDecimal("120.50"))));
        when(rentalDao.resolveDeposit(ALQUILER_ID, new BigDecimal("120.50"), AHORA)).thenReturn(true);

        assertEquals(new BigDecimal("379.50"),
                service.resolveDeposit(ALQUILER_ID, new BigDecimal("379.5")).depositReturned());
    }

    @Test
    void sePuedeNoDevolverNada() throws ApplicationException {
        when(rentalDao.findById(ALQUILER_ID)).thenReturn(Optional.of(alquiler(HOY.minusDays(1), null)),
                Optional.of(alquiler(HOY.minusDays(1), new BigDecimal("500.00"))));
        when(rentalDao.resolveDeposit(ALQUILER_ID, new BigDecimal("500.00"), AHORA)).thenReturn(true);

        assertEquals(new BigDecimal("0.00"), service.resolveDeposit(ALQUILER_ID, BigDecimal.ZERO).depositReturned());
    }

    @Test
    void loQueSeDevuelveDebeEstarEntreCeroYLaFianza() {
        when(rentalDao.findById(ALQUILER_ID)).thenReturn(Optional.of(alquiler(HOY.minusDays(1), null)));

        assertError("rental.invalidReturned", () -> service.resolveDeposit(ALQUILER_ID, new BigDecimal("-1")));
        assertError("rental.invalidReturned", () -> service.resolveDeposit(ALQUILER_ID, new BigDecimal("500.01")));
        assertError("rental.invalidReturned", () -> service.resolveDeposit(ALQUILER_ID, new BigDecimal("10.005")));
        assertError("rental.invalidReturned", () -> service.resolveDeposit(ALQUILER_ID, null));
        verify(rentalDao, never()).resolveDeposit(anyLong(), any(), any());
    }

    @Test
    void laFianzaNoSeRevisaHastaQuePasaElDia() {
        when(rentalDao.findById(ALQUILER_ID)).thenReturn(Optional.of(alquiler(HOY, null)));

        assertError("rental.depositNotPending", () -> service.resolveDeposit(ALQUILER_ID, BigDecimal.ZERO));
    }

    @Test
    void laFianzaSoloSeRevisaUnaVez() {
        when(rentalDao.findById(ALQUILER_ID)).thenReturn(Optional.of(alquiler(HOY.minusDays(1), BigDecimal.ZERO)));

        assertError("rental.depositNotPending", () -> service.resolveDeposit(ALQUILER_ID, BigDecimal.TEN));
    }

    @Test
    void laFianzaDeUnAlquilerCanceladoNoSeRevisa() {
        when(rentalDao.findById(ALQUILER_ID)).thenReturn(Optional.of(cancelado(HOY.minusDays(1))));

        assertError("rental.depositNotPending", () -> service.resolveDeposit(ALQUILER_ID, BigDecimal.ZERO));
    }

    @Test
    void siOtroLaRevisaALaVezNoSeRevisaDosVeces() {
        when(rentalDao.findById(ALQUILER_ID)).thenReturn(Optional.of(alquiler(HOY.minusDays(1), null)));
        when(rentalDao.resolveDeposit(ALQUILER_ID, new BigDecimal("0.00"), AHORA)).thenReturn(false);

        assertError("rental.depositNotPending", () -> service.resolveDeposit(ALQUILER_ID, new BigDecimal("500")));
    }

    @Test
    void noSeRevisaLaFianzaDeUnAlquilerQueNoExiste() {
        when(rentalDao.findById(ALQUILER_ID)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.resolveDeposit(ALQUILER_ID, BigDecimal.ZERO));
    }

    // --- Reparación ---

    @Test
    void unaOrdenDeReparacionCancelaLosAlquileresDeLosDiasQueOcupa() {
        when(rentalDao.cancelByTicket(PADEL_ID, MANANA, MANANA.plusDays(1), 12L, AHORA)).thenReturn(2);

        assertEquals(2, service.cancelForRepair(PADEL_ID, 12L, MANANA.atTime(20, 0), MANANA.plusDays(1).atTime(10, 0)));
    }

    @Test
    void unaReparacionQueAcabaAMedianocheNoOcupaElDiaSiguiente() {
        service.cancelForRepair(PADEL_ID, 12L, MANANA.atTime(18, 0), MANANA.plusDays(1).atStartOfDay());

        verify(rentalDao).cancelByTicket(PADEL_ID, MANANA, MANANA, 12L, AHORA);
    }

    @Test
    void unaReparacionSoloCancelaLosAlquileresDeSusDiasYRegistraLaDevolucion() {
        RentalDto alquiler = new RentalDto(3L, HOY, PADEL_ID, "Pádel", "Acme", "a@acme.es", "B1",
                new BigDecimal("100.00"), new BigDecimal("10.00"), new BigDecimal("500.00"), null, null,
                RentalStatus.ACTIVE, null, null, AHORA);
        // Acaba justo a medianoche: el día siguiente no se toca
        when(rentalDao.findActiveBetween(PADEL_ID, HOY, HOY)).thenReturn(List.of(alquiler));
        when(rentalDao.cancelByTicket(PADEL_ID, HOY, HOY, 12L, AHORA)).thenReturn(1);

        assertEquals(1, service.cancelForRepair(PADEL_ID, 12L, HOY.atTime(9, 0), HOY.plusDays(1).atStartOfDay()));

        verify(auditLog).record(AuditActor.SYSTEM, AuditAction.RENTAL_CANCELLED_BY_REPAIR, 3L, AuditDetails.of(
                "facility", "Pádel", "company", "Acme", "rentalDate", HOY,
                "refunded", new BigDecimal("610.00"), "ticketId", 12L));
    }

    @Test
    void seCuentanLosAlquileresQueCancelariaUnaReparacion() {
        when(rentalDao.findActiveDatesBetween(PADEL_ID, MANANA, MANANA.plusDays(1)))
                .thenReturn(List.of(MANANA, MANANA.plusDays(1)));

        assertEquals(2, service.countForRepair(PADEL_ID, MANANA.atTime(20, 0), MANANA.plusDays(1).atTime(10, 0)));
        verify(rentalDao, never()).cancelByTicket(anyLong(), any(), any(), anyLong(), any());
    }

    // --- Ayudas ---

    /** La instalación se puede alquilar ese día y tiene esas reservas de socios. */
    private void stubDiaLibre(FacilityDto facility, LocalDate date, ActiveBooking... bookings) {
        when(facilityDao.getById(facility.id())).thenReturn(Optional.of(facility));
        when(rentalDao.existsActiveOn(facility.id(), date)).thenReturn(false);
        when(courseDao.findByFacilityBetween(facility.id(), date, date)).thenReturn(List.of());
        when(repairOrderDao.findBlockingOn(facility.id(), date)).thenReturn(List.of());
        stubReservas(facility, date, bookings);
    }

    private void stubReservas(FacilityDto facility, LocalDate date, ActiveBooking... bookings) {
        when(bookingDao.findActiveByFacilityBetween(facility.id(), date.atStartOfDay(), date.plusDays(1).atStartOfDay()))
                .thenReturn(List.of(bookings));
    }

    private static ActiveBooking reserva(long id, String socio, LocalDateTime start) {
        return new ActiveBooking(id, 100 + id, socio, PADEL_ID, start, 1, "Pistas de Pádel");
    }

    private static Course curso(String nombre, EnumSet<DayOfWeek> dias) {
        return new Course(1L, nombre, new CourseSchedule(LocalDate.of(2026, 11, 2), LocalDate.of(2026, 12, 18),
                LocalTime.of(18, 0), 60, dias), 4, PADEL_ID, 2L);
    }

    private static NewRentalDto empresa(LocalDate date) {
        return NewRentalDto.forNewCompany(PADEL_ID, date, "Deportes Norte S.L.", "info@norte.es", "B12345678");
    }

    private static RentalDto alquiler(LocalDate date, BigDecimal deduction) {
        return new RentalDto(ALQUILER_ID, date, PADEL_ID, "Pistas de Pádel", "Deportes Norte S.L.", "info@norte.es",
                "B12345678", new BigDecimal("480.00"), new BigDecimal("0.00"), new BigDecimal("500.00"), deduction,
                deduction == null ? null : AHORA, RentalStatus.ACTIVE, null, null, date.minusDays(5).atTime(9, 0));
    }

    private static RentalDto cancelado(LocalDate date) {
        return new RentalDto(ALQUILER_ID, date, PADEL_ID, "Pistas de Pádel", "Deportes Norte S.L.", "info@norte.es",
                "B12345678", new BigDecimal("480.00"), new BigDecimal("0.00"), new BigDecimal("500.00"), null, null,
                RentalStatus.CANCELLED, date.minusDays(2).atTime(9, 0), 12L, date.minusDays(5).atTime(9, 0));
    }

    private static void assertError(String key, org.junit.jupiter.api.function.Executable action) {
        ValidationException e = assertThrows(ValidationException.class, action);
        assertEquals(key, e.getKey());
    }
}
