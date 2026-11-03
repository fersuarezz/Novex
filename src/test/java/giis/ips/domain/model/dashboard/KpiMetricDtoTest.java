package giis.ips.domain.model.dashboard;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class KpiMetricDtoTest {

    @Test
    void unaCuentaEnteraSeGuardaTalCual() {
        assertEquals(new KpiMetricDto("x", BigDecimal.valueOf(7), KpiUnit.COUNT), KpiMetricDto.count("x", 7));
    }

    @Test
    void unaDuracionSeGuardaEnMinutosEnteros() {
        assertEquals(BigDecimal.valueOf(95), KpiMetricDto.duration("x", Duration.ofMinutes(95).plusSeconds(29)).value());
        assertEquals(BigDecimal.valueOf(96), KpiMetricDto.duration("x", Duration.ofMinutes(95).plusSeconds(30)).value());
        assertEquals(KpiUnit.DURATION, KpiMetricDto.duration("x", Duration.ZERO).unit());
    }

    @Test
    void sinDuracionNoHayValor() {
        assertNull(KpiMetricDto.duration("x", null).value());
    }
}
