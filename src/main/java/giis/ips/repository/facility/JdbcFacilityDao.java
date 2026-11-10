package giis.ips.repository.facility;

import giis.ips.domain.model.facility.BookType;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.facility.map.FacilityMapDto;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.facility.NewFacilityDto;
import giis.ips.domain.model.facility.pool.PoolMeasurementDto;
import giis.ips.service.facility.FacilityDao;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Repository
public class JdbcFacilityDao implements FacilityDao {

    private static final String SELECT_FACILITIES = "SELECT f.id, f.name, f.type, ft.book_type, ft.allows_concurrent_courses, f.capacity,"
            + " f.team_id, f.min_capacity"
            + " FROM facility f JOIN facility_type ft ON ft.name = f.type";

    private static final String SELECT_TYPES = "SELECT name, book_type, allows_concurrent_courses FROM facility_type ORDER BY name";

    private static final String SQL_INSERT_FACILITY = "INSERT INTO facility (name, type, capacity, min_capacity) VALUES (?, ?, ?, ?)";

    private static final String SQL_INSERT_TYPE =
            "INSERT INTO facility_type (name, book_type, allows_concurrent_courses) VALUES (?, ?, ?)";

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

    private static final String SQL_FIND_MEASUREMENTS = """
        SELECT id, ph, free_chlorine, alcalinity, cyanuric_acid, calcium_hardness, measured_at, facility_id, user_id
        FROM pool_measurement
        WHERE facility_id = ?
        ORDER BY measured_at DESC, id DESC
        """;

    private static final String SQL_FIND_FOR_MAP = """
        SELECT f.id, f.name, f.type, ft.book_type, ft.allows_concurrent_courses, f.latitude, f.longitude, f.outline,
               f.capacity
        FROM facility f JOIN facility_type ft ON ft.name = f.type
        ORDER BY f.name
        """;

    private static final RowMapper<FacilityMapDto> MAP_MAPPER = (rs, rowNum) -> new FacilityMapDto(
            rs.getLong("id"),
            rs.getString("name"),
            new FacilityTypeDto(rs.getString("type"), BookType.valueOf(rs.getString("book_type")),
                    rs.getBoolean("allows_concurrent_courses")),
            rs.getObject("latitude", Double.class),
            rs.getObject("longitude", Double.class),
            rs.getString("outline"),
            rs.getInt("capacity")
    );

    private static final RowMapper<PoolMeasurementDto> MEASUREMENT_MAPPER = (rs, rowNum) -> new PoolMeasurementDto(
            rs.getLong("id"),
            rs.getBigDecimal("ph"),
            rs.getBigDecimal("free_chlorine"),
            rs.getBigDecimal("alcalinity"),
            rs.getBigDecimal("cyanuric_acid"),
            rs.getBigDecimal("calcium_hardness"),
            rs.getObject("measured_at", LocalDateTime.class),
            rs.getLong("facility_id"),
            rs.getLong("user_id")
    );

    private static final RowMapper<FacilityEntity> ENTITY_MAPPER = (rs, rowNum) -> new FacilityEntity(
            rs.getLong("id"),
            rs.getString("name"),
            rs.getString("type"),
            rs.getString("book_type"),
            rs.getBoolean("allows_concurrent_courses"),
            rs.getInt("capacity"),
            rs.getObject("team_id", Long.class),
            rs.getObject("min_capacity", Integer.class)
    );

    private static final RowMapper<FacilityTypeDto> TYPE_MAPPER = (rs, rowNum) -> new FacilityTypeDto(
            rs.getString("name"),
            BookType.valueOf(rs.getString("book_type")),
            rs.getBoolean("allows_concurrent_courses")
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
    public List<FacilityTypeDto> getAllTypes() {
        return jdbc.query(SELECT_TYPES, TYPE_MAPPER);
    }

    @Override
    public List<FacilityDto> getAvailableFacilities() {
        return jdbc.query(SELECT_FACILITIES + " WHERE f.team_id IS NULL", ENTITY_MAPPER)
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
    public boolean existsByName(String name) {
        return Boolean.TRUE.equals(
                jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM facility WHERE name = ?)", Boolean.class, name));
    }

    @Override
    public long insert(NewFacilityDto facility) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(SQL_INSERT_FACILITY, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, facility.name());
            ps.setString(2, facility.type());
            ps.setInt(3, facility.capacity());
            ps.setObject(4, facility.minCapacity());
            return ps;
        }, keyHolder);
        return Objects.requireNonNull(keyHolder.getKey()).longValue();
    }

    @Override
    public boolean existsTypeByName(String name) {
        return Boolean.TRUE.equals(
                jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM facility_type WHERE name = ?)", Boolean.class, name));
    }

    @Override
    public void insertType(FacilityTypeDto type) {
        jdbc.update(SQL_INSERT_TYPE, type.name(), type.bookType().name(), type.allowsConcurrentCourses());
    }

    @Override
    public List<FacilityDto> getAllPools() {
        return jdbc.query(SELECT_FACILITIES + " WHERE f.type = ?", ENTITY_MAPPER, FacilityTypeDto.POOL)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    public Optional<FacilityDto> getById(long id) {
        return jdbc.query(SELECT_FACILITIES + " WHERE f.id = ?", ENTITY_MAPPER, id)
                .stream()
                .findFirst()
                .map(this::toDto);
    }

    @Override
    public long measurePoolLevels(PoolMeasurementDto m) {
        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(SQL_INSERT_MEASUREMENT, new String[]{"id"});
            ps.setObject(1, m.ph());
            ps.setObject(2, m.freeChlorine());
            ps.setObject(3, m.alcalinity());
            ps.setObject(4, m.cyanuricAcid());
            ps.setObject(5, m.calciumHardness());
            ps.setObject(6, m.measuredAt());
            ps.setObject(7, m.facilityId());
            ps.setObject(8, m.userId());
            return ps;
        }, keyHolder);

        Number key = keyHolder.getKey();
        if (key == null) {
            throw new IllegalStateException();
        }
        return key.longValue();
    }

    @Override
    public List<PoolMeasurementDto> getPoolMeasurements(long facilityId) {
        return jdbc.query(SQL_FIND_MEASUREMENTS, MEASUREMENT_MAPPER, facilityId);
    }

    @Override
    public List<FacilityMapDto> getFacilitiesForMap() {
        return jdbc.query(SQL_FIND_FOR_MAP, MAP_MAPPER);
    }

    private FacilityDto toDto(FacilityEntity entity) {
        return new FacilityDto(
                entity.id(),
                entity.name(),
                new FacilityTypeDto(entity.type(), BookType.valueOf(entity.bookType()), entity.allowsConcurrentCourses()),
                entity.capacity(),
                entity.teamId(),
                entity.minCapacity()
        );
    }
}
