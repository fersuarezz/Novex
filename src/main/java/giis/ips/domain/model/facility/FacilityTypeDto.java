package giis.ips.domain.model.facility;

public record FacilityTypeDto(
        String name,
        BookType bookType
) {
    public static final String POOL = "POOL";

    public boolean isPool() {
        return POOL.equals(name);
    }
}
