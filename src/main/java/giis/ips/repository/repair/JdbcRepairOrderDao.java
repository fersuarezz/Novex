package giis.ips.repository.repair;

import giis.ips.domain.model.repair.RepairOrderDto;
import giis.ips.service.repair.RepairOrderDao;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

@Repository
@RequiredArgsConstructor
public class JdbcRepairOrderDao implements RepairOrderDao {

    private static final String SELECT_ORDERS =
            "SELECT id, ticket_id, facility_id, opened_by, actions, estimated_hours, opened_at, starts_at,"
                    + " expected_end_at, closed_at, closed_by FROM repair_order";
    // Fin real: el cierre manual si fue antes de la estimación
    private static final String ENDS_AT = " LEAST(expected_end_at, COALESCE(closed_at, expected_end_at))";
    // Sin cerrar y sin llegar a la estimación en el instante del parámetro
    private static final String UNFINISHED = " closed_at IS NULL AND expected_end_at > ?";

    private static final String LOCK_FACILITY = "SELECT id FROM facility WHERE id = ? FOR UPDATE";
    private static final String INSERT_ORDER =
            "INSERT INTO repair_order (ticket_id, facility_id, opened_by, actions, estimated_hours, opened_at,"
                    + " starts_at, expected_end_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?) RETURNING id";
    private static final String CLOSE_ORDER =
            "UPDATE repair_order SET closed_at = ?, closed_by = ? WHERE id = ? AND" + UNFINISHED;

    private static final String EXTEND_ORDER =
            "UPDATE repair_order SET estimated_hours = ?, expected_end_at = ? WHERE id = ? AND" + UNFINISHED;

    private static final RowMapper<RepairOrderDto> MAPPER = (rs, rowNum) -> new RepairOrderDto(
            rs.getLong("id"),
            rs.getLong("ticket_id"),
            rs.getLong("facility_id"),
            rs.getObject("opened_by", Long.class),
            rs.getString("actions"),
            rs.getInt("estimated_hours"),
            rs.getObject("opened_at", LocalDateTime.class),
            rs.getObject("starts_at", LocalDateTime.class),
            rs.getObject("expected_end_at", LocalDateTime.class),
            rs.getObject("closed_at", LocalDateTime.class),
            rs.getObject("closed_by", Long.class)
    );

    private final JdbcTemplate jdbc;

    @Override
    public void lockFacility(long facilityId) {
        jdbc.queryForList(LOCK_FACILITY, Long.class, facilityId);
    }

    @Override
    public long insert(long ticketId, long facilityId, long openedBy, String actions, int estimatedHours,
                       LocalDateTime openedAt, LocalDateTime startsAt, LocalDateTime expectedEndAt) {
        Long id = jdbc.queryForObject(INSERT_ORDER, Long.class, ticketId, facilityId, openedBy, actions,
                estimatedHours, openedAt, startsAt, expectedEndAt);
        return Objects.requireNonNull(id, "INSERT into repair_order returned a null id");
    }

    @Override
    public Optional<RepairOrderDto> findUnfinishedByTicket(long ticketId, LocalDateTime now) {
        return jdbc.query(SELECT_ORDERS + " WHERE ticket_id = ? AND" + UNFINISHED + " ORDER BY starts_at LIMIT 1",
                MAPPER, ticketId, now).stream().findFirst();
    }

    @Override
    public List<RepairOrderDto> findBlockingBetween(long facilityId, LocalDateTime from, LocalDateTime to) {
        return jdbc.query(SELECT_ORDERS + " WHERE facility_id = ? AND starts_at < ? AND" + ENDS_AT + " > ?"
                        + " ORDER BY starts_at, id",
                MAPPER, facilityId, to, from);
    }

    @Override
    public Set<Long> findTicketIdsInRepair(LocalDateTime now) {
        return new HashSet<>(jdbc.queryForList(
                "SELECT DISTINCT ticket_id FROM repair_order WHERE starts_at <= ? AND" + UNFINISHED,
                Long.class, now, now));
    }

    @Override
    public boolean isInRepair(long ticketId, LocalDateTime now) {
        Integer orders = jdbc.queryForObject(
                "SELECT COUNT(*) FROM repair_order WHERE ticket_id = ? AND starts_at <= ? AND" + UNFINISHED,
                Integer.class, ticketId, now, now);
        return orders != null && orders > 0;
    }

    @Override
    public int extend(long id, int estimatedHours, LocalDateTime expectedEndAt, LocalDateTime now) {
        return jdbc.update(EXTEND_ORDER, estimatedHours, expectedEndAt, id, now);
    }

    @Override
    public int close(long id, long closedBy, LocalDateTime closedAt) {
        return jdbc.update(CLOSE_ORDER, closedAt, closedBy, id, closedAt);
    }
}
