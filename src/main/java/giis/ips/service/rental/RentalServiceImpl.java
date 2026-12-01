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
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.rental.CompanyDto;
import giis.ips.domain.model.rental.NewRentalDto;
import giis.ips.domain.model.rental.RentalDto;
import giis.ips.domain.model.rental.RentalQuoteDto;
import giis.ips.service.booking.BookingDao;
import giis.ips.service.course.CourseDao;
import giis.ips.service.facility.FacilityDao;
import giis.ips.service.payment.PaymentDao;
import giis.ips.service.repair.RepairOrderDao;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(rollbackFor = ApplicationException.class)
public class RentalServiceImpl implements RentalService {

    private static final Logger logger = LoggerFactory.getLogger(RentalServiceImpl.class);

    static final int MAX_NAME_LENGTH = 150;
    static final int MAX_EMAIL_LENGTH = 255;
    static final int MAX_CIF_LENGTH = 16;

    private final RentalDao rentalDao;
    private final CompanyDao companyDao;
    private final BookingDao bookingDao;
    private final CourseDao courseDao;
    private final RepairOrderDao repairOrderDao;
    private final FacilityDao facilityDao;
    private final PaymentDao paymentDao;
    private final RentalFees fees;
    private final CancellationPolicy cancellationPolicy;
    private final ClubHours clubHours;
    private final Clock clock;
    private final AuditLog auditLog;

    @Override
    @Transactional(readOnly = true)
    public List<FacilityDto> listRentableFacilities() {
        return facilityDao.getAll().stream()
                .filter(f -> f.type().isBookable())
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CompanyDto> listCompanies() {
        return companyDao.findAll();
    }

    @Override
    public LocalDate firstRentableDate() {
        return LocalDate.now(clock).plusDays(1);
    }

    @Override
    public void checkDate(LocalDate date) throws ValidationException {
        if (date == null)
            throw new ValidationException("rental.dateRequired");
        if (date.isBefore(firstRentableDate()))
            throw new ValidationException("rental.tooSoon");
        if (!clubHours.isOpenOn(date.getDayOfWeek()))
            throw new ValidationException("rental.clubClosed");
    }

    @Override
    @Transactional(readOnly = true)
    public RentalQuoteDto quote(long facilityId, LocalDate date) throws ApplicationException {
        FacilityDto facility = rentableFacility(facilityId);
        validateDay(facility, date);
        return quoteFor(dayBookings(facility.id(), date).size());
    }

    @Override
    public RentalDto rent(NewRentalDto rental) throws ApplicationException {
        logger.info("Renting facility {} on {} to {}", rental.facilityId(), rental.date(),
                rental.companyId() != null ? "company " + rental.companyId()
                        : "new company '" + rental.companyName() + "' (" + rental.companyCif() + ")");

        NewCompany newCompany = rental.companyId() == null ? validateNewCompany(rental) : null;
        CompanyDto company = newCompany != null ? null : companyDao.findById(rental.companyId())
                .orElseThrow(() -> new ValidationException("rental.companyNotFound"));
        FacilityDto facility = rentableFacility(rental.facilityId());

        // Las reservas, las órdenes de reparación y los alquileres de una instalación se atienden de uno en uno. Los
        // cursos no: createCourse valida antes de bloquear la instalación
        bookingDao.lockFacility(facility.id());
        validateDay(facility, rental.date());

        List<ActiveBooking> cancelled = dayBookings(facility.id(), rental.date());
        RentalQuoteDto quote = quoteFor(cancelled.size());
        long companyId = newCompany == null ? rental.companyId()
                : companyDao.insert(newCompany.name(), newCompany.email(), newCompany.cif());
        long paymentId = paymentDao.addPayment(quote.total());
        long rentalId = rentalDao.insert(facility.id(), rental.date(), companyId, quote, paymentId);
        bookingDao.cancelByRental(cancelled.stream().map(ActiveBooking::id).toList(), rentalId);

        logger.info("Rental {} of facility {} on {} to company {} cancelled {} booking(s); paid {}",
                rentalId, facility.id(), rental.date(), companyId, cancelled.size(), quote.total());
        auditLog.record(AuditActor.CURRENT_USER, AuditAction.RENTAL_CREATED, rentalId, AuditDetails.of(
                "facility", facility.name(),
                "company", newCompany == null ? company.name() : newCompany.name(),
                "rentalDate", rental.date(),
                "price", quote.price(),
                "usesCharge", quote.usesCharge(),
                "deposit", quote.deposit(),
                "total", quote.total(),
                "cancelledBookings", cancelled.size()));
        cancelled.forEach(booking -> auditLog.record(AuditActor.SYSTEM, AuditAction.BOOKING_CANCELLED_BY_RENTAL,
                booking.id(), AuditDetails.of(
                        "rentalId", rentalId,
                        "clientId", booking.clientId(),
                        "client", booking.clientName(),
                        "facility", facility.name(),
                        "start", booking.start(),
                        "hours", booking.hours(),
                        "usesReturned", cancellationPolicy.clubReturnedUses())));
        return rentalDao.findById(rentalId)
                .orElseThrow(() -> new IllegalStateException("Alquiler " + rentalId + " recién creado no encontrado"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<RentalDto> listRentals() {
        return rentalDao.findAll();
    }

    @Override
    public RentalDto resolveDeposit(long rentalId, BigDecimal returned) throws ApplicationException {
        logger.info("Resolving deposit of rental {} returning {}", rentalId, returned);

        RentalDto rental = rentalDao.findById(rentalId)
                .orElseThrow(() -> new NotFoundException("rental.notFound"));
        if (!rental.canResolveDeposit(LocalDate.now(clock)))
            throw new ValidationException("rental.depositNotPending");
        if (returned == null || returned.signum() < 0 || returned.compareTo(rental.deposit()) > 0
                || returned.stripTrailingZeros().scale() > 2)
            throw new ValidationException("rental.invalidReturned", rental.deposit());

        BigDecimal deduction = rental.deposit().subtract(returned).setScale(2, RoundingMode.UNNECESSARY);
        if (!rentalDao.resolveDeposit(rentalId, deduction, LocalDateTime.now(clock)))
            throw new ValidationException("rental.depositNotPending");
        auditLog.record(AuditActor.CURRENT_USER, AuditAction.RENTAL_DEPOSIT_RESOLVED, rentalId, AuditDetails.of(
                "facility", rental.facilityName(),
                "company", rental.companyName(),
                "rentalDate", rental.date(),
                "deposit", rental.deposit(),
                "depositReturned", returned,
                "deduction", deduction));
        return rentalDao.findById(rentalId)
                .orElseThrow(() -> new IllegalStateException("Alquiler " + rentalId + " recién revisado no encontrado"));
    }

    @Override
    public int cancelForRepair(long facilityId, long ticketId, LocalDateTime from, LocalDateTime to) {
        // Antes de cancelarlos, para anotar en la auditoría lo que se devuelve a cada empresa
        List<RentalDto> affected = rentalDao.findActiveBetween(facilityId, from.toLocalDate(), lastDay(to));
        int cancelled = rentalDao.cancelByTicket(facilityId, from.toLocalDate(), lastDay(to), ticketId,
                LocalDateTime.now(clock));
        affected.forEach(rental -> auditLog.record(AuditActor.SYSTEM, AuditAction.RENTAL_CANCELLED_BY_REPAIR,
                rental.id(), AuditDetails.of(
                        "facility", rental.facilityName(),
                        "company", rental.companyName(),
                        "rentalDate", rental.date(),
                        "refunded", rental.total(),
                        "ticketId", ticketId)));
        if (cancelled > 0)
            logger.info("Repair order of ticket {} cancelled {} rental(s) of facility {} between {} and {}",
                    ticketId, cancelled, facilityId, from, to);
        return cancelled;
    }

    @Override
    @Transactional(readOnly = true)
    public int countForRepair(long facilityId, LocalDateTime from, LocalDateTime to) {
        return rentalDao.findActiveDatesBetween(facilityId, from.toLocalDate(), lastDay(to)).size();
    }

    private static LocalDate lastDay(LocalDateTime exclusiveEnd) {
        return exclusiveEnd.minusNanos(1).toLocalDate();
    }

    private FacilityDto rentableFacility(long facilityId) throws ValidationException {
        FacilityDto facility = facilityDao.getById(facilityId)
                .orElseThrow(() -> new ValidationException("rental.facilityNotFound"));
        if (!facility.type().isBookable())
            throw new ValidationException("rental.notRentable");
        return facility;
    }

    /**
     * Comprueba que la instalación se pueda alquilar ese día entero: a partir de mañana, con el club abierto, sin
     * otro alquiler, sin sesiones de cursos y sin órdenes de reparación ese día.
     */
    private void validateDay(FacilityDto facility, LocalDate date) throws ValidationException {
        checkDate(date);
        if (rentalDao.existsActiveOn(facility.id(), date))
            throw new ValidationException("rental.alreadyRented", date);
        Optional<Course> course = courseDao.findByFacilityBetween(facility.id(), date, date).stream()
                .filter(c -> c.schedule().occursOn(date))
                .findFirst();
        if (course.isPresent())
            throw new ValidationException("rental.courseClash", course.get().name(), date);
        if (!repairOrderDao.findBlockingOn(facility.id(), date).isEmpty())
            throw new ValidationException("rental.underRepair", date);
    }

    private record NewCompany(String name, String email, String cif) {
    }

    /**
     * Datos de la empresa nueva sin espacios de más. Solo se guardan: no se valida su formato. Si ya hay una con ese
     * CIF hay que elegirla entre las habituales.
     */
    private NewCompany validateNewCompany(NewRentalDto rental) throws ValidationException {
        String name = required(rental.companyName(), "rental.companyNameRequired", MAX_NAME_LENGTH);
        String email = required(rental.companyEmail(), "rental.companyEmailRequired", MAX_EMAIL_LENGTH);
        String cif = required(rental.companyCif(), "rental.companyCifRequired", MAX_CIF_LENGTH);
        if (companyDao.existsByCif(cif))
            throw new ValidationException("rental.companyCifExists", cif);
        return new NewCompany(name, email, cif);
    }

    private static String required(String value, String key, int maxLength) throws ValidationException {
        if (value == null || value.isBlank())
            throw new ValidationException(key);
        String trimmed = value.strip();
        if (trimmed.length() > maxLength)
            throw new ValidationException("rental.fieldTooLong", maxLength);
        return trimmed;
    }

    private List<ActiveBooking> dayBookings(long facilityId, LocalDate date) {
        return bookingDao.findActiveByFacilityBetween(facilityId, date.atStartOfDay(), date.plusDays(1).atStartOfDay());
    }

    private RentalQuoteDto quoteFor(int affectedBookings) {
        BigDecimal usesCharge = fees.individualUsePrice().multiply(BigDecimal.valueOf(affectedBookings))
                .setScale(2, RoundingMode.HALF_UP);
        return new RentalQuoteDto(fees.price(), affectedBookings, fees.individualUsePrice(), usesCharge,
                fees.deposit());
    }
}
