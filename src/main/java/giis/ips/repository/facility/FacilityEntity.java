package giis.ips.repository.facility;

record FacilityEntity(
        Long id,
        String name,
        String type,
        String bookType,
        Long teamId
) {
}
