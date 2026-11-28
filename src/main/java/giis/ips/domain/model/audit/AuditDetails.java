package giis.ips.domain.model.audit;

import jakarta.annotation.Nullable;

import java.math.BigDecimal;
import java.time.temporal.TemporalAccessor;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Datos de una acción auditada, en orden: {@code clave -> valor}. Se guardan como JSON y se muestran al auditor con el
 * texto {@code audit.detail.<clave>}. Los valores nulos no se guardan; las fechas van en ISO, los enumerados por su
 * nombre y las colecciones como listas.
 */
public final class AuditDetails {

    public static final AuditDetails NONE = new AuditDetails();

    private final Map<String, Object> values = new LinkedHashMap<>();

    private AuditDetails() {
    }

    /**
     * @param keysAndValues clave, valor, clave, valor...
     * @throws IllegalArgumentException si no van por parejas o alguna clave no es texto
     */
    public static AuditDetails of(Object... keysAndValues) {
        if (keysAndValues.length % 2 != 0) {
            throw new IllegalArgumentException("Las claves y los valores van por parejas");
        }
        AuditDetails details = new AuditDetails();
        for (int i = 0; i < keysAndValues.length; i += 2) {
            if (!(keysAndValues[i] instanceof String key)) {
                throw new IllegalArgumentException("La clave " + keysAndValues[i] + " no es un texto");
            }
            details.put(key, keysAndValues[i + 1]);
        }
        return details;
    }

    /** Una copia con un dato más (o sin cambios si el valor es nulo). */
    public AuditDetails with(String key, @Nullable Object value) {
        AuditDetails copy = new AuditDetails();
        copy.values.putAll(values);
        copy.put(key, value);
        return copy;
    }

    public Map<String, Object> asMap() {
        return Collections.unmodifiableMap(values);
    }

    public boolean isEmpty() {
        return values.isEmpty();
    }

    private void put(String key, @Nullable Object value) {
        Object normalized = normalize(value);
        if (normalized != null) {
            values.put(key, normalized);
        }
    }

    @Nullable
    private static Object normalize(@Nullable Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof String || value instanceof Boolean || value instanceof BigDecimal
                || value instanceof Integer || value instanceof Long) {
            return value;
        }
        if (value instanceof Number number) {
            return new BigDecimal(number.toString());
        }
        if (value instanceof Enum<?> e) {
            return e.name();
        }
        if (value instanceof TemporalAccessor) {
            return value.toString();
        }
        if (value instanceof Collection<?> collection) {
            return collection.stream().map(AuditDetails::normalize).filter(java.util.Objects::nonNull).toList();
        }
        return value.toString();
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof AuditDetails other && values.equals(other.values);
    }

    @Override
    public int hashCode() {
        return values.hashCode();
    }

    @Override
    public String toString() {
        return values.toString();
    }
}
