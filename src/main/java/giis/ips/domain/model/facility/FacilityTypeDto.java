package giis.ips.domain.model.facility;

public record FacilityTypeDto(
        String name,
        TypeUsage typeUsage,
        boolean allowsConcurrentCourses
) {
    public static final String POOL = "POOL";

    public FacilityTypeDto(String name, TypeUsage typeUsage) {
        this(name, typeUsage, false);
    }

    public boolean isPool() {
        return POOL.equals(name);
    }
}
