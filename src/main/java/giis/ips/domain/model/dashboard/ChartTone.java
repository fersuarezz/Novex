package giis.ips.domain.model.dashboard;

/**
 * Significado de un dato del gráfico; la vista lo traduce al color correspondiente. {@code PASSES}, {@code COURSES} y
 * {@code RENTALS} dan a cada actividad siempre el mismo color, aunque un filtro deje solo una.
 */
public enum ChartTone {
    PRIMARY, SUCCESS, WARNING, DANGER, NEUTRAL, PASSES, COURSES, RENTALS
}
