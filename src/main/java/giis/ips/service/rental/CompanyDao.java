package giis.ips.service.rental;

import giis.ips.domain.model.rental.CompanyDto;

import java.util.List;
import java.util.Optional;

public interface CompanyDao {

    /**
     * Empresas habituales (todas han alquilado alguna vez), por nombre.
     */
    List<CompanyDto> findAll();

    Optional<CompanyDto> findById(long id);

    boolean existsByCif(String cif);

    /**
     * @return identificador de la empresa
     */
    long insert(String name, String email, String cif);
}
