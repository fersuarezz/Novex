package giis.ips.domain.model.course;

/**
 * Inscripciones vigentes de un curso.
 *
 * @param enrolled inscripciones activas, las que ocupan plaza
 * @param waiting  inscripciones en lista de espera
 */
public record EnrollmentCount(int enrolled, int waiting) {

    public static final EnrollmentCount NONE = new EnrollmentCount(0, 0);
}
