package giis.ips.config;

import giis.ips.domain.model.pass.PassTypeDto;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PassTypesTest {

    private static final PassTypeDto CINCO = new PassTypeDto(5, new BigDecimal("10.00"));
    private static final PassTypeDto DIEZ = new PassTypeDto(10, new BigDecimal("18.00"));

    @Test
    void ordenaLosTiposDeMenosAMasUsos() {
        assertEquals(List.of(CINCO, DIEZ), new PassTypes(List.of(DIEZ, CINCO)).types());
    }

    @Test
    void priceByUsesDevuelveElPrecioDeCadaNumeroDeUsos() {
        assertEquals(Map.of(5, new BigDecimal("10.00"), 10, new BigDecimal("18.00")),
                new PassTypes(List.of(CINCO, DIEZ)).priceByUses());
    }

    @Test
    void admiteUnPrecioDeCero() {
        PassTypeDto gratis = new PassTypeDto(1, BigDecimal.ZERO);

        assertEquals(List.of(gratis), new PassTypes(List.of(gratis)).types());
    }

    @Test
    void sinTiposNoArranca() {
        assertThrows(IllegalArgumentException.class, () -> new PassTypes(null));
        assertThrows(IllegalArgumentException.class, () -> new PassTypes(List.of()));
    }

    @Test
    void rechazaUsosNoPositivos() {
        assertThrows(IllegalArgumentException.class, () -> new PassTypes(List.of(new PassTypeDto(0, BigDecimal.TEN))));
        assertThrows(IllegalArgumentException.class, () -> new PassTypes(List.of(new PassTypeDto(-1, BigDecimal.TEN))));
    }

    @Test
    void rechazaPreciosNegativosOVacios() {
        assertThrows(IllegalArgumentException.class, () -> new PassTypes(List.of(new PassTypeDto(5, new BigDecimal("-0.01")))));
        assertThrows(IllegalArgumentException.class, () -> new PassTypes(List.of(new PassTypeDto(5, null))));
    }

    @Test
    void rechazaDosTiposConLosMismosUsos() {
        assertThrows(IllegalArgumentException.class,
                () -> new PassTypes(List.of(CINCO, new PassTypeDto(5, new BigDecimal("12.00")))));
    }
}
