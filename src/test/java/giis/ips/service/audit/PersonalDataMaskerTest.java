package giis.ips.service.audit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PersonalDataMaskerTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            // DNI y NIE como recomienda la AEPD: se ven las cifras 4.ª a 7.ª
            "12345678Z                      | ***4567**",
            "X1234567L                      | ****4567*",
            "y7654321b                      | ****4321*",
            // IBAN: el país y los cuatro últimos dígitos
            "ES9121000418450200051332       | ES******************1332",
            "ES91 2100 0418 4502 0005 1332  | ES** **** **** **** **** 1332",
            // Correo: la primera letra y el dominio
            "laura.garcia@example.com       | l***@example.com",
            // Teléfono: los tres últimos dígitos
            "600123456                      | ******456",
            "+34 985 123 456                | ******456"
    })
    void ocultaCadaTipoDeDatoPersonal(String value, String expected) {
        assertEquals(expected, PersonalDataMasker.maskText(value));
    }

    @Test
    void ocultaLosDatosPersonalesDentroDeUnTextoLibre() {
        assertEquals("Llamar a ******456 o escribir a a***@club.es, DNI ***4567**",
                PersonalDataMasker.maskText("Llamar a 600123456 o escribir a ana@club.es, DNI 12345678Z"));
    }

    @Test
    void noTocaLoQueNoEsUnDatoPersonal() {
        String text = "Reserva de 2 horas el 2026-11-18T10:00 por 33.60 €, incidencia 123456789012";

        assertEquals(text, PersonalDataMasker.maskText(text));
        assertEquals("Piscina Cubierta", PersonalDataMasker.mask("facility", "Piscina Cubierta"));
        assertEquals("12.50", PersonalDataMasker.mask("total", "12.50"));
    }

    @Test
    void unaListaDeNifsSeOcultaEntera() {
        assertEquals("***4567**, ***1111**", PersonalDataMasker.mask("partnerNifs", "12345678Z, 11111111H"));
    }

    @Test
    void unDatoPersonalConFormatoRaroSeOcultaMenosLosDosUltimosCaracteres() {
        assertEquals("*******9Z", PersonalDataMasker.mask("nif", "1234-569Z"));
        assertEquals("**", PersonalDataMasker.mask("iban", "ES"));
    }

    @Test
    void losValoresVaciosONulosSeQuedanIgual() {
        assertNull(PersonalDataMasker.mask("nif", null));
        assertEquals("", PersonalDataMasker.mask("nif", ""));
        assertNull(PersonalDataMasker.maskText(null));
    }
}
