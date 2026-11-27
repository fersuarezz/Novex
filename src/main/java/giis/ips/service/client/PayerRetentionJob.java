package giis.ips.service.client;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Cada día borra el nombre y NIF que conservan los recibos de socios dados de baja cuyo plazo de conservación ha
 * terminado.
 */
@Component
public class PayerRetentionJob {

    private final ClientService clientService;

    public PayerRetentionJob(ClientService clientService) {
        this.clientService = clientService;
    }

    @Scheduled(cron = "0 30 3 * * *")
    public void purge() {
        clientService.purgeExpiredPayerData();
    }
}
