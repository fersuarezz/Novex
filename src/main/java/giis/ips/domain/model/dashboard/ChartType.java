package giis.ips.domain.model.dashboard;

/**
 * {@code BAR}: barras horizontales, una por punto. {@code SEGMENTED}: una sola barra repartida entre los puntos, como
 * el almacenamiento de iOS. {@code COLUMNS}: columnas apiladas en el tiempo; los puntos son la leyenda de las series,
 * con su total.
 */
public enum ChartType {
    BAR, SEGMENTED, COLUMNS
}
