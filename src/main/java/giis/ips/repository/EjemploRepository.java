package giis.ips.repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import giis.ips.model.Ejemplo;

@Repository
public class EjemploRepository {
	private final JdbcTemplate jdbc;
	private final BeanPropertyRowMapper<Ejemplo> mapper = new BeanPropertyRowMapper<>(Ejemplo.class);

	public EjemploRepository(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	public List<Ejemplo> findAll() {
		return jdbc.query("SELECT id, nombre, descripcion FROM ejemplo ORDER BY id", mapper);
	}

	public Optional<Ejemplo> findById(int id) {
		return jdbc.query("SELECT id, nombre, descripcion FROM ejemplo WHERE id = ?", mapper, id)
				.stream().findFirst();
	}

	public int insert(String nombre, String descripcion) {
		KeyHolder keyHolder = new GeneratedKeyHolder();
		jdbc.update(con -> {
			PreparedStatement ps = con.prepareStatement(
					"INSERT INTO ejemplo (nombre, descripcion) VALUES (?, ?)", Statement.RETURN_GENERATED_KEYS);
			ps.setString(1, nombre);
			ps.setString(2, descripcion);
			return ps;
		}, keyHolder);
		return keyHolder.getKey().intValue();
	}
}
