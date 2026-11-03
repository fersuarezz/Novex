package giis.ips.config;

import giis.ips.domain.model.pass.PassTypeDto;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Tipos de bono que se pueden comprar, leídos de config/passes.yml al arrancar.
 * Si el archivo no es válido la aplicación no arranca, para que el error se vea en el despliegue y no al comprar.
 */
@ConfigurationProperties(prefix = "passes")
public record PassTypes(List<PassTypeDto> types) {

    public PassTypes {
        if (types == null || types.isEmpty()) {
            throw new IllegalArgumentException("passes.types: hay que configurar al menos un tipo de bono");
        }

        Set<Integer> uses = new HashSet<>();
        for (PassTypeDto type : types) {
            if (type.uses() <= 0) {
                throw new IllegalArgumentException("passes.types: los usos deben ser mayores que 0 (" + type.uses() + ")");
            }
            if (type.basePrice() == null || type.basePrice().signum() < 0) {
                throw new IllegalArgumentException("passes.types: el bono de " + type.uses() + " usos necesita un precio no negativo");
            }
            if (!uses.add(type.uses())) {
                throw new IllegalArgumentException("passes.types: hay dos tipos de bono de " + type.uses() + " usos");
            }
        }

        types = types.stream().sorted(Comparator.comparingInt(PassTypeDto::uses)).toList();
    }

    public Map<Integer, BigDecimal> priceByUses() {
        return types.stream().collect(Collectors.toMap(PassTypeDto::uses, PassTypeDto::basePrice));
    }
}
