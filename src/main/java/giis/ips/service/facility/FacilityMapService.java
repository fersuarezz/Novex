package giis.ips.service.facility;

import giis.ips.domain.model.facility.map.FacilityMapItemDto;
import giis.ips.domain.model.facility.map.FacilityStatus;

import java.util.List;

public interface FacilityMapService {

    /**
     * Instalaciones del mapa con su estado actual, los cursillos de hoy y si el usuario tiene reserva en ellas.
     * Los tres filtros se combinan; un filtro a {@code null} (o {@code false}) no filtra.
     *
     * @param type         nombre del tipo de instalación, o {@code null} para todos
     * @param status       estado actual de la instalación, o {@code null} para todos
     * @param onlyReserved si es {@code true}, solo las instalaciones en las que el usuario tiene reservas
     */
    List<FacilityMapItemDto> getMap(long userId, String type, FacilityStatus status, boolean onlyReserved);
}
