package giis.ips.service.pool;

public interface PoolMeasurementDao {
    boolean belongsToFacility(long poolMeasurementId, long facilityId);
}
