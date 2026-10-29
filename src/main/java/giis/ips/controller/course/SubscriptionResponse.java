package giis.ips.controller.course;

import giis.ips.domain.model.course.SubscriptionStatus;

/**
 * Resultado de inscribirse: si el cliente tiene plaza o espera en la lista, y el aviso para mostrarle.
 */
public record SubscriptionResponse(SubscriptionStatus status, String mensaje) {
}
