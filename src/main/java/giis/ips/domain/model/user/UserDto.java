package giis.ips.domain.model.user;

public record UserDto(
        long id,
        String name,
        String surname,
        Role role,
        boolean active
) {

}
