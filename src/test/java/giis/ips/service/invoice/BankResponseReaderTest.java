package giis.ips.service.invoice;

import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.invoice.BankResponse;
import giis.ips.domain.model.invoice.ReturnedReceipt;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BankResponseReaderTest {

    private static final BankResponse DOS_DEVUELTOS = new BankResponse(3L, List.of(
            new ReturnedReceipt(7L, "Sin fondos"),
            new ReturnedReceipt(9L, "Cuenta cancelada; avisar al cliente")));

    private final BankResponseReader reader = new BankResponseReader(List.of(
            new JsonBankResponseParser(), new XmlBankResponseParser(), new CsvBankResponseParser()));

    // --- JSON ---

    @Test
    void leeJson() throws ValidationException {
        assertEquals(DOS_DEVUELTOS, read("respuesta.json", """
                {"batchId": 3, "rejected": [
                    {"receiptId": 7, "reason": "Sin fondos"},
                    {"receiptId": "9", "reason": " Cuenta cancelada; avisar al cliente "}
                ]}"""));
    }

    @Test
    void leeJsonSinDevueltos() throws ValidationException {
        assertEquals(new BankResponse(3L, List.of()), read("respuesta.json", "{\"batchId\": 3, \"rejected\": []}"));
        assertEquals(new BankResponse(3L, List.of()), read("respuesta.json", "{\"batchId\": 3}"));
    }

    @Test
    void jsonMalFormadoFalla() {
        assertKey("receipt.response.malformed", "respuesta.json", "{\"batchId\": 3,");
        assertKey("receipt.response.malformed", "respuesta.json", "[1, 2]");
        assertKey("receipt.response.malformed", "respuesta.json", "{\"batchId\": 3, \"rejected\": 7}");
    }

    @Test
    void jsonSinLoteFalla() {
        assertKey("receipt.response.missingField", "respuesta.json", "{\"rejected\": []}");
    }

    // --- XML ---

    @Test
    void leeXml() throws ValidationException {
        assertEquals(DOS_DEVUELTOS, read("respuesta.xml", """
                <?xml version="1.0" encoding="UTF-8"?>
                <bankResponse>
                    <batchId>3</batchId>
                    <rejected>
                        <receipt><receiptId>7</receiptId><reason>Sin fondos</reason></receipt>
                        <receipt>
                            <receiptId> 9 </receiptId>
                            <reason>Cuenta cancelada; avisar al cliente</reason>
                        </receipt>
                    </rejected>
                </bankResponse>"""));
    }

    @Test
    void leeXmlSinDevueltos() throws ValidationException {
        assertEquals(new BankResponse(3L, List.of()),
                read("respuesta.XML", "<bankResponse><batchId>3</batchId><rejected/></bankResponse>"));
    }

    @Test
    void xmlMalFormadoFalla() {
        assertKey("receipt.response.malformed", "respuesta.xml", "<bankResponse><batchId>3</batchId>");
    }

    @Test
    void xmlConDtdFalla() {
        assertKey("receipt.response.malformed", "respuesta.xml", """
                <?xml version="1.0"?>
                <!DOCTYPE bankResponse [<!ENTITY xxe SYSTEM "file:///etc/passwd">]>
                <bankResponse><batchId>&xxe;</batchId></bankResponse>""");
    }

    @Test
    void xmlSinMotivoFalla() {
        assertKey("receipt.response.reasonRequired", "respuesta.xml",
                "<bankResponse><batchId>3</batchId><rejected><receipt><receiptId>7</receiptId></receipt></rejected>"
                        + "</bankResponse>");
    }

    // --- CSV ---

    @Test
    void leeCsvSeparadoPorPuntoYComa() throws ValidationException {
        assertEquals(DOS_DEVUELTOS, read("respuesta.csv", """
                batchId;receiptId;reason
                3;7;Sin fondos

                3;9;"Cuenta cancelada; avisar al cliente"
                """));
    }

    @Test
    void leeCsvSeparadoPorComasConBom() throws ValidationException {
        assertEquals(new BankResponse(3L, List.of(new ReturnedReceipt(7L, "Dice \"no\", sin más"))),
                read("respuesta.csv", "﻿BATCHID,receiptId,reason\r\n3,7,\"Dice \"\"no\"\", sin más\"\r\n"));
    }

    @Test
    void leeCsvSinDevueltos() throws ValidationException {
        assertEquals(new BankResponse(3L, List.of()), read("respuesta.csv", "batchId;receiptId;reason\n3;;\n"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "id;motivo\\n3;Sin fondos                       | receipt.response.malformed",
            "batchId;receiptId;reason                        | receipt.response.missingField",
            "batchId;receiptId;reason\\n3;7                  | receipt.response.badRow",
            "batchId;receiptId;reason\\n3;7;\"Sin fondos     | receipt.response.badRow",
            "batchId;receiptId;reason\\n3;7;Sin fondos\\n4;8;Sin fondos | receipt.response.severalBatches",
            "batchId;receiptId;reason\\ntres;7;Sin fondos    | receipt.response.invalidId",
            "batchId;receiptId;reason\\n3;-7;Sin fondos      | receipt.response.invalidId",
            "batchId;receiptId;reason\\n3;7;                 | receipt.response.reasonRequired",
    })
    void csvIncorrectoFalla(String contenido, String clave) {
        assertKey(clave, "respuesta.csv", contenido.replace("\\n", "\n"));
    }

    // --- Comunes ---

    @Test
    void unReciboRepetidoFalla() {
        ValidationException error = assertThrows(ValidationException.class, () -> read("respuesta.csv",
                "batchId;receiptId;reason\n3;7;Sin fondos\n3;7;Cuenta cancelada"));

        assertEquals("receipt.response.duplicated", error.getKey());
        assertArrayEquals(new Object[]{7L}, error.getArgs());
    }

    @Test
    void unMotivoDemasiadoLargoFalla() {
        String largo = "x".repeat(BankResponseReader.MAX_REASON_LENGTH + 1);

        assertKey("receipt.response.reasonTooLong", "respuesta.csv", "batchId;receiptId;reason\n3;7;" + largo);
    }

    @ParameterizedTest
    @ValueSource(strings = {"respuesta.txt", "respuesta", "respuesta.json.pdf"})
    void unFormatoNoAdmitidoFalla(String fichero) {
        ValidationException error = assertThrows(ValidationException.class, () -> read(fichero, "{}"));

        assertEquals("receipt.response.unsupportedFormat", error.getKey());
        assertArrayEquals(new Object[]{"csv, json, xml"}, error.getArgs());
    }

    @Test
    void unFicheroVacioFalla() {
        assertKey("receipt.response.empty", "respuesta.json", "");
    }

    @Test
    void supportedExtensionsSonLasDeTodosLosFormatos() {
        assertEquals(Set.of("csv", "json", "xml"), reader.supportedExtensions());
    }

    private BankResponse read(String fichero, String contenido) throws ValidationException {
        return reader.read(fichero, contenido.getBytes(StandardCharsets.UTF_8));
    }

    private void assertKey(String clave, String fichero, String contenido) {
        ValidationException error = assertThrows(ValidationException.class, () -> read(fichero, contenido));
        assertEquals(clave, error.getKey());
    }
}
