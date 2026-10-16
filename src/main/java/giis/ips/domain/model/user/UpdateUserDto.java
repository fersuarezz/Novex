package giis.ips.domain.model.user;

public record UpdateUserDto(
        String nif,
        String name,
        String surname,
        String email
) {
}
