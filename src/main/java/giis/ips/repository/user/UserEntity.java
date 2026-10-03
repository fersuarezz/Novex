package giis.ips.repository.user;

record UserEntity(
        Long id,
        String nif,
        String name,
        String surname,
        String email,
        String role,
        Boolean active,
        Long teamId
) {
}