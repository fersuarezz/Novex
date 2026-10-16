package giis.ips.repository.facility;

import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.facility.FacilityType;
import giis.ips.domain.model.facility.pool.PoolMeasurementDto;
import giis.ips.service.facility.FacilityDao;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class JdbcFacilityDao implements FacilityDao {

    private static final String SELECT_FACILITIES = "SELECT id, name, type, team_id FROM facility";

    private static final String SQL_FIND_ALL = """
            SELECT id, name, team_id
            FROM facility
            ORDER BY name
            """;

    private static final String SQL_INSERT_MEASUREMENT = """
        INSERT INTO pool_measurement (
            ph, free_chlorine, alcalinity, cyanuric_acid,
            calcium_hardness, measured_at, facility_id, user_id
        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
        """;

    private static final RowMapper<FacilityEntity> ENTITY_MAPPER = (rs, rowNum) -> new FacilityEntity(
            rs.getLong("id"),
            rs.getString("name"),
            rs.getString("type"),
            rs.getObject("team_id", Long.class)
    );

    private final JdbcTemplate jdbc;

    public JdbcFacilityDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<FacilityDto> getAll() {
        return jdbc.query(SELECT_FACILITIES, ENTITY_MAPPER)
                .stream()
                .map(this::toDto)
                .toList();
    }


    @Override
    public List<FacilityDto> getAvailableFacilities() {
        return jdbc.query(SELECT_FACILITIES + " WHERE team_id IS NULL", ENTITY_MAPPER)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    public boolean exists(long facilityId) {
        return Boolean.TRUE.equals(
                jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM facility WHERE id = ?)", Boolean.class, facilityId));
    }

    @Override
    public List<FacilityDto> getAllPools() {
        return jdbc.query(SELECT_FACILITIES + " WHERE type = 'POOL'", ENTITY_MAPPER)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    public Optional<FacilityDto> getById(long id) {
        return jdbc.query(SELECT_FACILITIES + " WHERE id = ?", ENTITY_MAPPER, id)
                .stream()
                .findFirst()
                .map(this::toDto);
    }

    @Override
    public void measurePoolLevels(PoolMeasurementDto m) {
        jdbc.update(SQL_INSERT_MEASUREMENT,
                m.ph(), m.freeChlorine(), m.alcalinity(), m.cyanuricAcid(),
                m.calciumHardness(), m.measuredAt(), m.facilityId(), m.userId());
    }

    private FacilityDto toDto(FacilityEntity entity) {
        return new FacilityDto(
                entity.id(),
                entity.name(),
                FacilityType.valueOf(entity.type()),
                        entity.teamId()
        );
    }
}
