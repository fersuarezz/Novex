package giis.ips.service.audit;

import giis.ips.domain.model.audit.ActorRole;
import giis.ips.domain.model.audit.AuditAction;
import giis.ips.domain.model.audit.AuditActor;
import giis.ips.domain.model.audit.AuditDetails;
import giis.ips.domain.model.audit.NewAuditEntry;
import giis.ips.domain.model.user.UserDto;
import giis.ips.service.user.UserDao;
import jakarta.annotation.Nullable;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
@RequiredArgsConstructor
public class AuditLogImpl implements AuditLog {

    private static final Logger logger = LoggerFactory.getLogger(AuditLogImpl.class);

    private final AuditDao auditDao;
    private final UserDao userDao;
    private final CurrentUser currentUser;
    private final Clock clock;

    @Override
    public void record(AuditActor actor, AuditAction action, @Nullable Long entityId, AuditDetails details) {
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
        NewAuditEntry entry = resolve(actor)
                .map(user -> new NewAuditEntry(now, user.id(), user.name() + " " + user.surname(), rolesOf(user.id()),
                        action, entityId, details))
                .orElseGet(() -> new NewAuditEntry(now, null, null, List.of(ActorRole.SYSTEM), action, entityId,
                        details));
        long id = auditDao.insert(entry);
        logger.debug("Audit entry {}: {} on {} {} by {}", id, action, action.entity(), entityId,
                entry.actorId() == null ? "system" : entry.actorId());
    }

    private Optional<UserDto> resolve(AuditActor actor) {
        Optional<Long> userId = switch (actor.kind()) {
            case USER -> Optional.of(actor.userId());
            case CURRENT_USER -> currentUser.id();
            case SYSTEM -> Optional.empty();
        };
        return userId.map(id -> userDao.getById(id)
                .orElseThrow(() -> new IllegalStateException("El usuario " + id + " que hace la acción no existe")));
    }

    /** Ordenados como el enumerado, para que la misma persona aparezca siempre igual. */
    private List<ActorRole> rolesOf(long userId) {
        return userDao.getRoles(userId).stream()
                .sorted()
                .map(role -> ActorRole.valueOf(role.name()))
                .toList();
    }
}
