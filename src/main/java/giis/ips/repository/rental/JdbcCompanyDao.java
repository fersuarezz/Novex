package giis.ips.repository.rental;

import giis.ips.domain.model.rental.CompanyDto;
import giis.ips.service.rental.CompanyDao;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class JdbcCompanyDao implements CompanyDao {

    private static final String SELECT_COMPANIES = "SELECT id, name, email, cif FROM company";

    private static final RowMapper<CompanyDto> MAPPER = (rs, rowNum) -> new CompanyDto(
            rs.getLong("id"),
            rs.getString("name"),
            rs.getString("email"),
            rs.getString("cif")
    );

    private final JdbcTemplate jdbc;

    @Override
    public List<CompanyDto> findAll() {
        return jdbc.query(SELECT_COMPANIES + " ORDER BY name, id", MAPPER);
    }

    @Override
    public Optional<CompanyDto> findById(long id) {
        return jdbc.query(SELECT_COMPANIES + " WHERE id = ?", MAPPER, id).stream().findFirst();
    }

    @Override
    public boolean existsByCif(String cif) {
        Boolean exists = jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM company WHERE cif = ?)", Boolean.class, cif);
        return Boolean.TRUE.equals(exists);
    }

    @Override
    public long insert(String name, String email, String cif) {
        Long id = jdbc.queryForObject("INSERT INTO company (name, email, cif) VALUES (?, ?, ?) RETURNING id",
                Long.class, name, email, cif);
        return Objects.requireNonNull(id, "INSERT into company returned a null id");
    }
}
