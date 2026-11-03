package giis.ips.domain.model.dashboard;

/** Inscripciones actuales de un curso que se imparte durante el periodo. */
public record CourseEnrolmentDto(long courseId, String name, int capacity, long active, long waitlist) {
}
