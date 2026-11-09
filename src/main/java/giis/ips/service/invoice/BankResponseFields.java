package giis.ips.service.invoice;

import giis.ips.domain.exception.ValidationException;

/**
 * Conversión de los campos de texto comunes a los formatos de respuesta del banco.
 */
final class BankResponseFields {

    private BankResponseFields() {
    }

    /**
     * Identificador de lote o de recibo: un entero positivo.
     */
    static long id(String value, String field) throws ValidationException {
        if (value == null || value.isBlank())
            throw new ValidationException("receipt.response.missingField", field);
        try {
            long id = Long.parseLong(value.strip());
            if (id > 0)
                return id;
        } catch (NumberFormatException e) {
            // se informa igual que un identificador no positivo
        }
        throw new ValidationException("receipt.response.invalidId", field, value.strip());
    }
}
