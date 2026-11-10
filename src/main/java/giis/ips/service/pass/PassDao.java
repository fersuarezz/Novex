package giis.ips.service.pass;

import giis.ips.domain.model.pass.PassDto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface PassDao {
    /** @param price precio base del bono, sin descuentos; sirve para repartir el pago entre los bonos de la compra */
    long addPass(long clientId, String facilityType, int uses, BigDecimal price, long paymentId);
    int useOnce(long passId);
    Optional<Integer> usesRemaining(long passId);
    List<PassDto> getPassesByClientId(long clientId);
}
