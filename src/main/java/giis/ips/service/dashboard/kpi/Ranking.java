package giis.ips.service.dashboard.kpi;

import giis.ips.domain.model.dashboard.ChartPointDto;

import java.util.Comparator;
import java.util.List;

/**
 * Orden de las barras: de mayor a menor, para comparar de un vistazo. A igual valor va antes el que tiene más gente
 * en lista de espera (un curso lleno con cola antes que uno solo lleno); si no, se respeta el orden recibido.
 */
final class Ranking {

    private Ranking() {
    }

    static List<ChartPointDto> byValue(List<ChartPointDto> points) {
        return points.stream()
                .sorted(Comparator.comparing(ChartPointDto::value).thenComparingLong(ChartPointDto::waitlist).reversed())
                .toList();
    }
}
