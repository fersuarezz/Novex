package giis.ips.repository.employee;

record EmployeeEntity(
        long id,
        String nif,
        String name,
        String surname,
        String email,
        boolean active,
        Long teamId
) {
}
