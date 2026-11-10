package giis.ips.domain.model.dashboard;

import jakarta.annotation.Nullable;

import java.math.BigDecimal;

/**
 * Un dato de un gráfico.
 *
 * @param labelKey  clave de mensaje de la etiqueta, o nula si la etiqueta es un dato (por ejemplo, el nombre de una instalación)
 * @param labelText texto que se muestra si no hay clave o si la clave no está traducida
 * @param href      ruta de la aplicación (sin contexto) a la que lleva pulsar el dato, o nula si no tiene vista de detalle
 * @param tone      significado del dato para colorearlo; nulo usa el color por defecto del gráfico
 */
public record ChartPointDto(
        @Nullable String labelKey,
        String labelText,
        BigDecimal value,
        @Nullable String href,
        @Nullable ChartTone tone,
        long waitlist
) {

    /** Etiqueta traducible, por ejemplo un estado: {@code ticket.status.OPEN}. */
    public static ChartPointDto translated(String labelKey, BigDecimal value, @Nullable String href) {
        return new ChartPointDto(labelKey, labelKey, value, href, null, 0);
    }

    /** Etiqueta traducible con texto de reserva para valores dinámicos, como los tipos de instalación. */
    public static ChartPointDto translated(String labelKey, String fallback, BigDecimal value, @Nullable String href) {
        return new ChartPointDto(labelKey, fallback, value, href, null, 0);
    }

    /** Etiqueta que ya es el texto final, como el nombre de una instalación o de un curso. */
    public static ChartPointDto literal(String text, BigDecimal value, @Nullable String href) {
        return new ChartPointDto(null, text, value, href, null, 0);
    }

    public ChartPointDto withTone(ChartTone tone) {
        return new ChartPointDto(labelKey, labelText, value, href, tone, waitlist);
    }

    /**
     * Personas en lista de espera, para que un curso lleno con gente esperando no parezca uno que solo está lleno.
     * En el resto de gráficas es 0.
     */
    public ChartPointDto withWaitlist(long waitlist) {
        return new ChartPointDto(labelKey, labelText, value, href, tone, waitlist);
    }
}
