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
