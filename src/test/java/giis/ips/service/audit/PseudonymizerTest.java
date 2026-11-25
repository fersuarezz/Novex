package giis.ips.service.audit;

import giis.ips.domain.model.user.UserDto;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PseudonymizerTest {

    private final Pseudonymizer pseudonymizer = new Pseudonymizer("clave-de-pruebas");

    private final UserDto laura = new UserDto(1, "Laura", "García López", true);
    private final UserDto carla = new UserDto(4, "Carla", "Soto Mora", true);
    private final UserDto ana = new UserDto(7, "Ana", "Ruiz", true);
    private final UserDto anaRuizGil = new UserDto(8, "Ana", "Ruiz Gil", true);
    // Dos personas que se llaman igual
    private final UserDto pedro = new UserDto(10, "Pedro", "Gil", true);
    private final UserDto otroPedro = new UserDto(11, "Pedro", "Gil", true);

    private final PeopleDirectory people = pseudonymizer.directory(List.of(laura, carla, ana, anaRuizGil, pedro, otroPedro));

    @Test
    void cadaUsuarioTieneSiempreElMismoSeudonimoYDistintoDeLosDemas() {
        assertEquals(pseudonymizer.of(1), pseudonymizer.of(1));
        assertNotEquals(pseudonymizer.of(1), pseudonymizer.of(2));
        assertTrue(pseudonymizer.of(1).matches("U-[0-9A-F]{8}"), pseudonymizer.of(1));
    }

    @Test
    void sinLaClaveNoSePuedeSacarElSeudonimo() {
        assertNotEquals(pseudonymizer.of(1), new Pseudonymizer("otra-clave").of(1));
        assertThrows(IllegalStateException.class, () -> new Pseudonymizer(" "));
    }

    @Test
    void unNombreLlevaElSeudonimoDeSuUsuarioSinImportarMayusculasNiTildes() {
        assertEquals(pseudonymizer.of(1), people.ofName("Laura García López"));
        assertEquals(pseudonymizer.of(1), people.ofName("laura  garcia lopez"));
    }

    @Test
    void unNombreQueNoEsDeNadieOQueCompartenVariosNoLlevaElDeNingunUsuario() {
        String desconocido = people.ofName("Nadie Conocido");
        assertEquals(desconocido, people.ofName("nadie conocido"));
        assertTrue(desconocido.startsWith("U-"));

        String pedros = people.ofName("Pedro Gil");
        assertNotEquals(pseudonymizer.of(10), pedros);
        assertNotEquals(pseudonymizer.of(11), pedros);
    }

    @Test
    void enUnTextoSeCambianLosNombresCompletos() {
        assertEquals("Avisado " + pseudonymizer.of(4) + ", que lo vio con " + pseudonymizer.of(1) + ".",
                people.replaceNames("Avisado Carla Soto Mora, que lo vio con laura garcía lópez."));
        // El nombre más largo gana: "Ana Ruiz Gil" no se queda en "Ana Ruiz" + " Gil"
        assertEquals("Llamó " + pseudonymizer.of(8), people.replaceNames("Llamó Ana Ruiz Gil"));
        assertEquals("Llamó " + pseudonymizer.of(7) + " ayer", people.replaceNames("Llamó Ana Ruiz ayer"));
    }

    @Test
    void unNombreDePilaSueltoOParteDeOtraPalabraNoSeCambia() {
        assertEquals("Laura vino", people.replaceNames("Laura vino"));
        assertEquals("Carla Soto Moraleja", people.replaceNames("Carla Soto Moraleja"));
    }
}
