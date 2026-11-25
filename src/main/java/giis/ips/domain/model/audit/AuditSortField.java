package giis.ips.domain.model.audit;

import java.util.Arrays;
import java.util.Optional;

/**
 * Columnas por las que se puede ordenar el registro. {@code property} es el nombre que viaja en la URL
 * ({@code sort=occurredAt,desc}); cualquier otro se ignora.
 */
public enum AuditSortField {
    OCCURRED_AT("occurredAt"),
    ACTOR("actor"),
    MODULE("module"),
    ACTION("action"),
    ENTITY("entity");

    private final String property;

    AuditSortField(String property) {
        this.property = property;
    }

    public String property() {
        return property;
    }

    public static Optional<AuditSortField> ofProperty(String property) {
        return Arrays.stream(values()).filter(field -> field.property.equals(property)).findFirst();
    }
}
