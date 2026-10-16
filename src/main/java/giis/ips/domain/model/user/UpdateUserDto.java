package giis.ips.domain.model.user;

public record UpdateUserDto(
        String name,
        String surname,
        String email
) {
}
