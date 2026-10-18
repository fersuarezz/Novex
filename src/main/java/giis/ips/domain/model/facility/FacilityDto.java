package giis.ips.domain.model.facility;

public record FacilityDto(
        long id,
        String name,
        FacilityType type,
        Long teamId
) {
}