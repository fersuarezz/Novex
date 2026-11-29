package giis.ips.service.audit;

import giis.ips.domain.model.audit.AuditEntryDto;
import giis.ips.domain.model.audit.AuditFilter;
import giis.ips.domain.model.audit.NewAuditEntry;
import giis.ips.domain.model.user.UserDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;

/**
 * Registro de auditoría. Solo se puede añadir y consultar: la base de datos rechaza modificar o borrar entradas.
 * Las consultas devuelven los datos tal como se guardaron, sin enmascarar.
 */
public interface AuditDao {

    long insert(NewAuditEntry entry);

    /**
     * Una página de lo que cumple el filtro. Se ordena por las propiedades de {@link giis.ips.domain.model.audit.AuditSortField}
     * que traiga {@code pageable} (las demás se ignoran) y, a igualdad, de la más reciente a la más antigua.
     */
    Page<AuditEntryDto> find(AuditFilter filter, Pageable pageable);

    /** Todo lo que cumple el filtro, en el orden de {@link #find}. */
    List<AuditEntryDto> findAll(AuditFilter filter, Sort sort);

    /** Usuarios que aparecen en el registro, con su nombre actual, ordenados por nombre. */
    List<UserDto> findActors();

    /** Todos los usuarios, para cambiar sus nombres por seudónimos allí donde aparezcan. */
    List<UserDto> findPeople();
}
