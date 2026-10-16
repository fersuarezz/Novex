package giis.ips.repository.pool;

import giis.ips.service.pool.PoolMeasurementDao;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@RequiredArgsConstructor
@Repository
public class JdbcPoolMeasurementDao implements PoolMeasurementDao {

    private final JdbcTemplate jdbc;

    @Override
    public boolean belongsToFacility(long poolMeasurementId, long facilityId) {
        return !jdbc.query("SELECT 1 FROM pool_measurement WHERE id = ? AND facility_id = ?", (rs, rowNum) -> 1,  poolMeasurementId, facilityId)
                .isEmpty();
    }
}
