package giis.ips.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * MODELO (entidad): representa una fila de la tabla Ejemplo.
 * Solo contiene datos, sin logica de negocio ni acceso a la base de datos.
 * Los nombres de los atributos coinciden con los de las columnas para que
 * BeanPropertyRowMapper los rellene automaticamente.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Ejemplo {
	private int id;
	private String nombre;
	private String descripcion;
}
