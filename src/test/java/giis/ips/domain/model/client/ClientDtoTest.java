package giis.ips.domain.model.client;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ClientDtoTest {

    // age() usa la fecha de hoy, así que los nacimientos se calculan a partir de ella
    private static final LocalDate HOY = LocalDate.now();

    @Test
    void laEdadSonLosAnosCumplidos() {
        assertEquals(30, nacidoEl(HOY.minusYears(30)).age());
    }

    @Test
    void quienCumpleHoyYaTieneLaEdadNueva() {
        assertEquals(18, nacidoEl(HOY.minusYears(18)).age());
        assertEquals(65, nacidoEl(HOY.minusYears(65)).age());
    }

    @Test
    void quienCumpleMananaTodaviaNoLaTiene() {
        assertEquals(17, nacidoEl(HOY.minusYears(18).plusDays(1)).age());
    }

    private static ClientDto nacidoEl(LocalDate nacimiento) {
        return new ClientDto(4, "Carla", "Soto Mora", true, nacimiento, "ES9121000418450200051332", null);
    }
}
