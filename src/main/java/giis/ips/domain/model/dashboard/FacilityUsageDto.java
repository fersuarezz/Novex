package giis.ips.domain.model.dashboard;

/** Reservas de una instalación en un periodo. */
public record FacilityUsageDto(long facilityId, String facilityName, long bookings) {
}
