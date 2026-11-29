package giis.ips.repository.booking;

import giis.ips.domain.model.booking.ActiveBooking;
import giis.ips.domain.model.booking.BookingSlotDto;
import giis.ips.domain.model.booking.BookingStatus;
import giis.ips.domain.model.booking.CancellableBooking;
import giis.ips.domain.model.booking.CancellationReason;
import giis.ips.domain.model.booking.ClientBookingDto;
import giis.ips.domain.model.facility.BookType;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.service.booking.BookingDao;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Repository
public class JdbcBookingDao implements BookingDao {

    private static final String SELECT_BOOKINGS =
            "SELECT b.id, p.client_id, CONCAT(u.name, ' ', u.surname) AS client_name, b.facility_id, b.reserved_at,"
                    + " b.duration_hours, f.name AS facility_name"
                    + " FROM booking b JOIN `pass` p ON p.id = b.pass_id JOIN `user` u ON u.id = p.client_id"
                    + " JOIN facility f ON f.id = b.facility_id";
    private static final String ACTIVE = " b.status = '" + BookingStatus.ACTIVE + "'";
    private static final String ORDER_BY_START = " ORDER BY b.reserved_at, b.id";

    // Reservas activas de todos los socios en un día, para el mapa
    private static final String SELECT_BOOKINGS_ON =
            "SELECT b.facility_id, p.client_id, b.reserved_at, b.duration_hours, CONCAT(u.name, ' ', u.surname) AS client_name"
                    + " FROM booking b JOIN `pass` p ON p.id = b.pass_id JOIN `user` u ON u.id = p.client_id"
                    + " WHERE" + ACTIVE + " AND b.reserved_at >= ? AND b.reserved_at < ?" + ORDER_BY_START;

    // Reservas del socio con lo que necesita su panel: instalación, curso que la canceló y quién la hizo
    private static final String SELECT_CLIENT_BOOKINGS =
            "SELECT b.id, b.facility_id, f.name AS facility_name, ft.book_type, b.reserved_at, b.duration_hours, b.status,"
                    + " b.cancelled_at, e.name AS course_name, b.cancel_reason, b.booked_by, b.cancelled_by_client, b.pass_refunded,"
                    + " b.cancel_requested_at, COALESCE(f.min_capacity, " + FacilityDto.DEFAULT_MIN_CAPACITY + ") AS min_capacity,"
                    + " CONCAT(bu.name, ' ', bu.surname) AS booked_by_name"
                    + " FROM booking b JOIN `pass` p ON p.id = b.pass_id"
                    + " JOIN facility f ON f.id = b.facility_id JOIN facility_type ft ON ft.name = f.type"
                    + " LEFT JOIN `event` e ON e.id = b.cancel_event_id LEFT JOIN `user` bu ON bu.id = b.booked_by"
                    + " WHERE p.client_id = ?";
    // Resto de miembros de cada grupo del socio: misma instalación, hora, estado y socio que reservó
    private static final String GROUP_MEMBERS =
            "SELECT b.id, CONCAT(u.name, ' ', u.surname) AS member_name, o.cancel_requested_at IS NOT NULL AS requested"
                    + " FROM booking b JOIN `pass` p ON p.id = b.pass_id"
                    + " JOIN booking o ON o.facility_id = b.facility_id AND o.reserved_at = b.reserved_at"
                    + " AND o.status = b.status AND o.booked_by = b.booked_by AND o.id <> b.id"
                    + " JOIN `pass` op ON op.id = o.pass_id JOIN `user` u ON u.id = op.client_id"
                    + " WHERE p.client_id = ? ORDER BY u.name, u.surname";

    // Bonos a los que les queda algún uso
    private static final String SELECT_PASSES_WITH_USES =
            "SELECT id, facility_type, remaining_uses FROM `pass` WHERE client_id = ? AND remaining_uses > 0";

    private static final String LOCK_FACILITY = "SELECT id FROM facility WHERE id = ? FOR UPDATE";
    private static final String INSERT_BOOKING =
            "INSERT INTO booking (reserved_at, duration_hours, pass_id, facility_id, booked_by) VALUES (?, ?, ?, ?, ?)"
                    + " RETURNING id";
    private static final String CANCEL_BOOKINGS =
            "UPDATE booking b SET b.status = '" + BookingStatus.CANCELLED + "', b.cancelled_at = CURRENT_TIMESTAMP,"
                    + " b.cancel_event_id = :course, b.cancel_reason = '" + CancellationReason.COURSE + "',"
                    + " b.pass_refunded = TRUE WHERE b.id IN (:ids) AND" + ACTIVE;
    private static final String CANCEL_BOOKINGS_BY_CLUB =
            "UPDATE booking b SET b.status = '" + BookingStatus.CANCELLED + "', b.cancelled_at = CURRENT_TIMESTAMP,"
                    + " b.cancel_reason = :reason, b.pass_refunded = TRUE WHERE b.id IN (:ids) AND" + ACTIVE;
    private static final String CANCEL_BY_RENTAL =
            "UPDATE booking b SET b.status = '" + BookingStatus.CANCELLED + "', b.cancelled_at = CURRENT_TIMESTAMP,"
                    + " b.cancel_rental_id = :rental, b.cancel_reason = '" + CancellationReason.THIRD_PARTY_RENTAL + "',"
                    + " b.pass_refunded = TRUE WHERE b.id IN (:ids) AND" + ACTIVE;
    // Las que coinciden en algún momento con [desde, hasta), incluidas las que ya están en curso
    private static final String SELECT_BOOKING_IDS_FOR_REPAIR =
            "SELECT b.id FROM booking b WHERE b.facility_id = ? AND" + ACTIVE + " AND b.reserved_at < ?"
                    + " AND b.reserved_at + INTERVAL b.duration_hours HOUR > ?";

    // Cancelación por el propio socio
    private static final String SELECT_CANCELLABLE =
            "SELECT b.id, p.client_id, b.facility_id, b.reserved_at, b.duration_hours, b.status, b.booked_by,"
                    + " b.cancel_requested_at FROM booking b JOIN `pass` p ON p.id = b.pass_id";
    private static final String CANCEL_BY_CLIENT =
            "UPDATE booking b SET b.status = '" + BookingStatus.CANCELLED + "', b.cancelled_at = ?,"
                    + " b.cancelled_by_client = TRUE, b.pass_refunded = ? WHERE b.id = ? AND" + ACTIVE;
    private static final String RETURN_USE =
            "UPDATE `pass` p JOIN booking b ON b.pass_id = p.id SET p.remaining_uses = p.remaining_uses + 1"
                    + " WHERE b.id = ?";
    private static final String REQUEST_CANCEL =
            "UPDATE booking b SET b.cancel_requested_at = ? WHERE b.id = ? AND" + ACTIVE;
    // Cuentan las que canceló el socio y las que pidió cancelar en grupo, desde que lo pidió; cada una una sola vez
    private static final String COUNT_CANCELLED_BY_CLIENT =
            "SELECT COUNT(*) FROM booking b JOIN `pass` p ON p.id = b.pass_id"
                    + " WHERE p.client_id = ? AND (b.cancel_requested_at IS NOT NULL"
                    + " OR (b.status = '" + BookingStatus.CANCELLED + "' AND b.cancelled_by_client))"
                    + " AND COALESCE(b.cancel_requested_at, b.cancelled_at) >= ?";
    private static final String SELECT_BLOCKED_UNTIL = "SELECT booking_blocked_until FROM client WHERE id = ?";
    private static final String BLOCK_UNTIL = "UPDATE client SET booking_blocked_until = ? WHERE id = ?";
    private static final String USE_PASS =
            "UPDATE `pass` SET remaining_uses = remaining_uses - 1 WHERE id = ? AND remaining_uses > 0";
    // Por cada reserva que cancela el club se devuelve el uso gastado y se suma uno extra de compensación, ambos al
    // mismo bono (misma instalación), aunque varias reservas gastaran el mismo bono
    private static final int EXTRA_USES_PER_CANCELLED_BOOKING = 1;
    private static final String RETURN_USES =
            "UPDATE `pass` p JOIN (SELECT pass_id, COUNT(*) AS n FROM booking WHERE id IN (:ids) GROUP BY pass_id) c"
                    + " ON c.pass_id = p.id SET p.remaining_uses = p.remaining_uses"
                    + " + c.n * (1 + " + EXTRA_USES_PER_CANCELLED_BOOKING + ")";

    private static final RowMapper<ActiveBooking> ACTIVE_MAPPER = (rs, rowNum) -> new ActiveBooking(
            rs.getLong("id"),
            rs.getLong("client_id"),
            rs.getString("client_name"),
            rs.getLong("facility_id"),
            rs.getObject("reserved_at", LocalDateTime.class),
            rs.getInt("duration_hours"),
            rs.getString("facility_name")
    );

    private static final RowMapper<BookingSlotDto> BOOKING_SLOT_MAPPER = (rs, rowNum) -> new BookingSlotDto(
            rs.getLong("facility_id"),
            rs.getLong("client_id"),
            rs.getObject("reserved_at", LocalDateTime.class),
            rs.getInt("duration_hours"),
            rs.getString("client_name")
    );

    private static final RowMapper<CancellableBooking> CANCELLABLE_MAPPER = (rs, rowNum) -> new CancellableBooking(
            rs.getLong("id"),
            rs.getLong("client_id"),
            rs.getLong("facility_id"),
            rs.getObject("reserved_at", LocalDateTime.class),
            rs.getInt("duration_hours"),
            BookingStatus.valueOf(rs.getString("status")),
            rs.getObject("booked_by", Long.class),
            rs.getObject("cancel_requested_at", LocalDateTime.class)
    );

    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate namedJdbc;

    public JdbcBookingDao(JdbcTemplate jdbc, NamedParameterJdbcTemplate namedJdbc) {
        this.jdbc = jdbc;
        this.namedJdbc = namedJdbc;
    }

    @Override
    public void lockFacility(long facilityId) {
        jdbc.queryForList(LOCK_FACILITY, Long.class, facilityId);
    }

    @Override
    public List<ActiveBooking> findActiveByFacilityBetween(long facilityId, LocalDateTime from, LocalDateTime to) {
        return jdbc.query(SELECT_BOOKINGS + " WHERE" + ACTIVE + " AND b.facility_id = ?"
                + " AND b.reserved_at >= ? AND b.reserved_at < ?" + ORDER_BY_START, ACTIVE_MAPPER, facilityId, from, to);
    }

    @Override
    public List<ActiveBooking> findActiveOfClientByTypeStrictlyBetween(long clientId, String facilityType,
                                                                       LocalDateTime from, LocalDateTime to) {
        return jdbc.query(SELECT_BOOKINGS + " WHERE" + ACTIVE + " AND f.type = ? AND p.client_id = ?"
                + " AND b.reserved_at > ? AND b.reserved_at < ?" + ORDER_BY_START, ACTIVE_MAPPER,
                facilityType, clientId, from, to);
    }

    @Override
    public Optional<Long> findOldestPassIdWithUses(long clientId, String facilityType) {
        return jdbc.query(SELECT_PASSES_WITH_USES + " AND facility_type = ? ORDER BY bought_at, id LIMIT 1",
                (rs, rowNum) -> rs.getLong("id"), clientId, facilityType).stream().findFirst();
    }

    @Override
    public Map<String, Integer> countUnusedPasses(long clientId) {
        return jdbc.query(SELECT_PASSES_WITH_USES,
                        (rs, rowNum) -> Map.entry(rs.getString("facility_type"), rs.getInt("remaining_uses")), clientId)
                .stream()
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, Integer::sum, TreeMap::new));
    }

    @Override
    public long insert(long passId, long facilityId, LocalDateTime start, int hours, long bookedBy) {
        if (jdbc.update(USE_PASS, passId) != 1)
            throw new IllegalStateException("Al bono " + passId + " no le quedan usos");
        Long id = jdbc.queryForObject(INSERT_BOOKING, Long.class, start, hours, passId, facilityId, bookedBy);
        return Objects.requireNonNull(id, "INSERT into booking returned a null id");
    }

    @Override
    public void cancelByCourse(Collection<Long> bookingIds, long courseId) {
        List<Long> active = onlyActive(bookingIds);
        if (active.isEmpty())
            return;
        Map<String, Object> params = Map.of("ids", active, "course", courseId);
        namedJdbc.update(CANCEL_BOOKINGS, params);
        namedJdbc.update(RETURN_USES, params);
    }

    // Solo se compensa lo que esta llamada cancela: una reserva ya cancelada no se compensa otra vez
    private List<Long> onlyActive(Collection<Long> bookingIds) {
        if (bookingIds.isEmpty())
            return List.of();
        return namedJdbc.queryForList("SELECT b.id FROM booking b WHERE b.id IN (:ids) AND" + ACTIVE,
                Map.of("ids", bookingIds), Long.class);
    }

    @Override
    public void cancelByClub(Collection<Long> bookingIds, CancellationReason reason) {
        List<Long> active = onlyActive(bookingIds);
        if (active.isEmpty())
            return;
        Map<String, Object> params = Map.of("ids", active, "reason", reason.name());
        namedJdbc.update(CANCEL_BOOKINGS_BY_CLUB, params);
        namedJdbc.update(RETURN_USES, params);
    }

    @Override
    public void cancelByRental(Collection<Long> bookingIds, long rentalId) {
        if (bookingIds.isEmpty())
            return;
        Map<String, Object> params = Map.of("ids", bookingIds, "rental", rentalId);
        int cancelled = namedJdbc.update(CANCEL_BY_RENTAL, params);
        if (cancelled != bookingIds.size())
            throw new IllegalStateException("El alquiler " + rentalId + " canceló " + cancelled + " reservas en vez de "
                    + bookingIds.size());
        namedJdbc.update(RETURN_USES, params);
    }

    @Override
    public int countForRepair(long facilityId, LocalDateTime from, LocalDateTime to) {
        return jdbc.queryForList(SELECT_BOOKING_IDS_FOR_REPAIR, Long.class, facilityId, to, from).size();
    }

    @Override
    public int cancelForRepair(long facilityId, LocalDateTime from, LocalDateTime to) {
        List<Long> ids = jdbc.queryForList(SELECT_BOOKING_IDS_FOR_REPAIR, Long.class, facilityId, to, from);
        cancelByClub(ids, CancellationReason.REPAIR);
        return ids.size();
    }

    @Override
    public List<ClientBookingDto> findByClient(long clientId) {
        // Por reserva: el resto del grupo y, de ellos, quiénes han pedido cancelar
        Map<Long, List<String>> members = new HashMap<>();
        Map<Long, List<String>> requesting = new HashMap<>();
        jdbc.query(GROUP_MEMBERS, rs -> {
            long id = rs.getLong("id");
            String name = rs.getString("member_name");
            members.computeIfAbsent(id, k -> new ArrayList<>()).add(name);
            if (rs.getBoolean("requested"))
                requesting.computeIfAbsent(id, k -> new ArrayList<>()).add(name);
        }, clientId);

        return jdbc.query(SELECT_CLIENT_BOOKINGS + " ORDER BY b.reserved_at DESC, b.id DESC", (rs, rowNum) -> {
            long id = rs.getLong("id");
            Long bookedBy = rs.getObject("booked_by", Long.class);
            String reason = rs.getString("cancel_reason");
            return new ClientBookingDto(
                    id,
                    rs.getLong("facility_id"),
                    rs.getString("facility_name"),
                    BookType.valueOf(rs.getString("book_type")),
                    rs.getObject("reserved_at", LocalDateTime.class),
                    BookingStatus.valueOf(rs.getString("status")),
                    rs.getObject("cancelled_at", LocalDateTime.class),
                    rs.getString("course_name"),
                    bookedBy == null || bookedBy == clientId ? null : rs.getString("booked_by_name"),
                    members.getOrDefault(id, List.of()),
                    rs.getInt("duration_hours"),
                    rs.getBoolean("cancelled_by_client"),
                    rs.getBoolean("pass_refunded"),
                    rs.getObject("cancel_requested_at", LocalDateTime.class),
                    requesting.getOrDefault(id, List.of()),
                    rs.getInt("min_capacity"),
                    reason == null ? null : CancellationReason.valueOf(reason));
        }, clientId);
    }

    @Override
    public List<BookingSlotDto> getBookingsOn(LocalDate day) {
        return jdbc.query(SELECT_BOOKINGS_ON, BOOKING_SLOT_MAPPER, day.atStartOfDay(), day.plusDays(1).atStartOfDay());
    }

    @Override
    public Optional<CancellableBooking> findCancellable(long bookingId) {
        return jdbc.query(SELECT_CANCELLABLE + " WHERE b.id = ?", CANCELLABLE_MAPPER, bookingId).stream().findFirst();
    }

    @Override
    public List<CancellableBooking> findActiveGroup(long facilityId, LocalDateTime start, Long bookedBy) {
        // <=> para que también agrupe las antiguas, sin socio que reservó
        return jdbc.query(SELECT_CANCELLABLE + " WHERE" + ACTIVE + " AND b.facility_id = ? AND b.reserved_at = ?"
                + " AND b.booked_by <=> ? ORDER BY b.id", CANCELLABLE_MAPPER, facilityId, start, bookedBy);
    }

    @Override
    public void cancelByClient(long bookingId, LocalDateTime cancelledAt, boolean refund) {
        if (jdbc.update(CANCEL_BY_CLIENT, cancelledAt, refund, bookingId) != 1)
            throw new IllegalStateException("La reserva " + bookingId + " no está activa");
        if (refund)
            jdbc.update(RETURN_USE, bookingId);
    }

    @Override
    public void requestCancel(long bookingId, LocalDateTime requestedAt) {
        if (jdbc.update(REQUEST_CANCEL, requestedAt, bookingId) != 1)
            throw new IllegalStateException("La reserva " + bookingId + " no está activa");
    }

    @Override
    public int countCancelledByClientSince(long clientId, LocalDateTime since) {
        Integer count = jdbc.queryForObject(COUNT_CANCELLED_BY_CLIENT, Integer.class, clientId, since);
        return count == null ? 0 : count;
    }

    @Override
    public Optional<LocalDateTime> findBlockedUntil(long clientId) {
        return jdbc.query(SELECT_BLOCKED_UNTIL, (rs, rowNum) -> rs.getObject(1, LocalDateTime.class), clientId)
                .stream()
                .filter(Objects::nonNull)
                .findFirst();
    }

    @Override
    public void blockUntil(long clientId, LocalDateTime until) {
        jdbc.update(BLOCK_UNTIL, until, clientId);
    }
}
