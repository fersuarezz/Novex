package giis.ips.domain.model.facility;

public record FacilityDto(
        long id,
        String name,
        FacilityTypeDto type,
        int capacity,
        Long teamId
) {
    public boolean isPool() {
        return type.isPool();
    }
}
