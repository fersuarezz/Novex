package giis.ips.repository.facility;

record FacilityEntity(
        Long id,
        String name,
        String type,
        String bookType,
        boolean allowsConcurrentCourses,
        int capacity,
        Long teamId,
        Integer minCapacity
) {
}
