package giis.ips.domain.model.booking;

import jakarta.annotation.Nullable;

/**
 * Socio con el que se comparte una reserva en grupo. Se le busca por su DNI para no mostrar la lista de socios.
 *
 * @param name nombre y apellidos, o null si no hay ningún socio activo con ese DNI
 */
public record PartnerDto(long id, String nif, @Nullable String name) {

    public static PartnerDto unknown(String nif) {
        return new PartnerDto(0, nif, null);
    }

    public boolean isKnown() {
        return name != null;
    }

    /**
     * DNI tal como se guarda: sin espacios y en mayúsculas.
     */
    public static String normalizeNif(String nif) {
        return nif == null ? "" : nif.replaceAll("\\s", "").toUpperCase();
    }
}
