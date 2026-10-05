package giis.ips.domain.model.user;

public record NewUserDto(
        String nif,
        String name,
        String surname,
        String email,
        Role role,
        boolean active
) {
}
