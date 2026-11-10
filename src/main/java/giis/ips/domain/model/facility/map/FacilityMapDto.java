package giis.ips.domain.model.facility.map;

import giis.ips.domain.model.facility.FacilityTypeDto;

/**
 * Instalación tal como se dibuja en el mapa.
 *
 * @param latitude  centro de la instalación (grados, WGS84), o {@code null} si no está ubicada
 * @param longitude centro de la instalación (grados, WGS84), o {@code null} si no está ubicada
 * @param outline   contorno en JSON, {@code [[lat, lng], ...]}, o {@code null} si solo se conoce el centro
 * @param capacity  aforo: en las de uso individual, cuántos socios pueden reservar la misma hora
 */
public record FacilityMapDto(
        long id,
        String name,
        FacilityTypeDto type,
        Double latitude,
        Double longitude,
        String outline,
        int capacity
) {
    public boolean isLocated() {
        return latitude != null && longitude != null;
    }
}
