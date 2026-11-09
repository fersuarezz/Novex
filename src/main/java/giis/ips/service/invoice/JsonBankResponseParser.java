package giis.ips.service.invoice;

import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.invoice.BankResponse;
import giis.ips.domain.model.invoice.ReturnedReceipt;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Respuesta del banco en JSON:
 * <pre>
 * {"batchId": 3, "rejected": [{"receiptId": 7, "reason": "Sin fondos"}]}
 * </pre>
 */
@Component
public class JsonBankResponseParser implements BankResponseParser {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    @Override
    public Set<String> extensions() {
        return Set.of("json");
    }

    @Override
    public BankResponse parse(byte[] content) throws ValidationException {
        JsonNode root;
        try {
            root = MAPPER.readTree(content);
        } catch (JacksonException e) {
            throw new ValidationException("receipt.response.malformed", e.getOriginalMessage());
        }
        if (root == null || !root.isObject())
            throw new ValidationException("receipt.response.malformed", "{\"batchId\": ..., \"rejected\": [...]}");

        long batchId = id(root.get("batchId"), "batchId");
        JsonNode rejected = root.get("rejected");
        List<ReturnedReceipt> returned = new ArrayList<>();
        if (rejected != null && !rejected.isNull()) {
            if (!rejected.isArray())
                throw new ValidationException("receipt.response.malformed", "\"rejected\": [...]");
            for (JsonNode receipt : rejected) {
                JsonNode reason = receipt.get("reason");
                returned.add(new ReturnedReceipt(id(receipt.get("receiptId"), "receiptId"),
                        reason == null || reason.isNull() ? null : reason.asString().strip()));
            }
        }
        return new BankResponse(batchId, returned);
    }

    private static long id(JsonNode node, String field) throws ValidationException {
        if (node != null && (node.isIntegralNumber() || node.isString()))
            return BankResponseFields.id(node.asString(), field);
        throw new ValidationException("receipt.response.missingField", field);
    }
}
