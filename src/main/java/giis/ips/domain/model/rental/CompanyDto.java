package giis.ips.domain.model.rental;

/**
 * Empresa externa a la que se ha alquilado alguna instalación.
 */
public record CompanyDto(long id, String name, String email, String cif) {
}
