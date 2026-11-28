package giis.ips.domain.model.audit;

/**
 * Rol con el que aparece quien hizo una acción: los de {@link giis.ips.domain.model.user.Role} y, para las
 * automáticas, el sistema. Se guarda el rol que tenía al hacerla.
 */
public enum ActorRole {
    ADMIN, EMPLOYEE, CLIENT, AUDITOR, SYSTEM
}
