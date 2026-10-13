package giis.ips.repository.absence;

import giis.ips.domain.model.absence.AbsenceDto;
import giis.ips.service.absence.AbsenceRequestDao;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.jdbc.core.RowMapper;

import java.time.LocalDate;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class JdbcAbsenceRequestDao implements AbsenceRequestDao {

    private static final String SQL_FIND_APPROVED_COVERING = """
            SELECT requester_id AS user_id, startDate, days
            FROM absence_request
            WHERE status = 'APPROVED'
              AND startDate <= ?
              AND DATE_ADD(startDate, INTERVAL days DAY) > ?
            """;

    private static final String SQL_HAS_APPROVED_COVERING = """
        SELECT EXISTS (
            SELECT 1 FROM absence_request
            WHERE requester_id = ?
              AND status = 'APPROVED'
              AND startDate <= ?
              AND DATE_ADD(startDate, INTERVAL days DAY) > ?
        )
        """;


    private final JdbcTemplate jdbc;

    private static final RowMapper<AbsenceRequestEntity> ENTITY_MAPPER = (rs, rowNum) -> new AbsenceRequestEntity(
            rs.getLong("user_id"),
            rs.getObject("startDate", LocalDate.class),
            rs.getInt("days"));


    @Override
    public List<AbsenceDto> findApprovedCovering(LocalDate date) {
        return jdbc.query(SQL_FIND_APPROVED_COVERING, ENTITY_MAPPER, date, date)
                .stream().map(this::toDto).toList();
    }




    @Override
    public boolean hasApprovedCovering(long userId, LocalDate date) {
        return Boolean.TRUE.equals(
                jdbc.queryForObject(SQL_HAS_APPROVED_COVERING, Boolean.class, userId, date, date));
    }


    private AbsenceDto toDto(AbsenceRequestEntity entity) {
        return new AbsenceDto(entity.userId(), entity.startDate(), entity.days());
    }
}