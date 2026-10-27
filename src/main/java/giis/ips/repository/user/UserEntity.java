package giis.ips.repository.user;

record UserEntity(
        long id,
        String name,
        String surname,
        String role,
        boolean active
) {
}
