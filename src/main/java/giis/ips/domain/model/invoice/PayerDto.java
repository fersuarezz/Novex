package giis.ips.domain.model.invoice;

/**
 * Nombre y NIF del pagador de un recibo, conservados cuando el socio se da de baja.
 */
public record PayerDto(String name, String nif) {
}
