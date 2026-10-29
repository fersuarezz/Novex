package giis.ips.service.facility;

import giis.ips.domain.model.facility.map.FacilityMapItemDto;
import giis.ips.domain.model.facility.map.FacilityStatus;

import java.util.List;

public interface FacilityMapService {

    /**
     * Instalaciones del mapa con su estado actual, los cursillos de hoy y si al usuario le queda alguna reserva
     * en ellas hoy (la que está en marcha o las siguientes).
     * Los dos filtros se combinan; un filtro a {@code null} no filtra.
     *
     * @param type   nombre del tipo de instalación, o {@code null} para todos
     * @param status estado actual de la instalación, o {@code null} para todos
     */
    List<FacilityMapItemDto> getMap(long userId, String type, FacilityStatus status);
}
