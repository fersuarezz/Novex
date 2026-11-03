package giis.ips.domain.model.facility;

public record FacilityTypeDto(
        String name,
        BookType bookType,
        boolean allowsConcurrentCourses
) {
    public static final String POOL = "POOL";

    public FacilityTypeDto(String name, BookType bookType) {
        this(name, bookType, false);
    }

    public boolean isPool() {
        return POOL.equals(name);
    }
}
