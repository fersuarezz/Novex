package giis.ips.domain.model.course;

import java.util.List;

/**
 * Plazas que puede tener un curso nuevo en una instalación con un horario dado.
 *
 * @param facilityCapacity aforo de la instalación
 * @param available        plazas máximas que admite el curso: el aforo menos lo que ocupan los demás cursos
 *                         que coinciden con él, o cero si la instalación no admite varios cursos a la vez
 * @param overlapping      nombres de los cursos que coinciden con el horario
 */
public record SeatAvailability(int facilityCapacity, int available, List<String> overlapping) {
}
