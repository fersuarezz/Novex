package giis.ips.service.course;

import giis.ips.config.ClubHours;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.course.NewCourseDto;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CourseValidatorTest {

    // Los tests no deben depender del dia en que se ejecutan (martes)
    private static final LocalDate HOY = LocalDate.of(2026, 10, 27);
    private static final Clock RELOJ = Clock.fixed(
            HOY.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());

    private static final LocalDate LUNES = LocalDate.of(2026, 11, 2);
    private static final Set<DayOfWeek> LUNES_Y_MIERCOLES = EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY);

    private final CourseValidator validator = new CourseValidator(
            new ClubHours(LocalTime.of(8, 0), LocalTime.of(22, 0)), RELOJ);

    @Test
    void unCursoCorrectoEsValido() {
        assertDoesNotThrow(() -> validator.validate(curso()));
    }

    @Test
    void elNombreEsObligatorio() {
        assertError("course.nameRequired", conNombre(null));
        assertError("course.nameRequired", conNombre("   "));
    }

    @Test
    void elNombreNoPuedeSuperarElMaximo() {
        assertDoesNotThrow(() -> validator.validate(conNombre("a".repeat(CourseValidator.MAX_NAME_LENGTH))));
        assertError("course.nameTooLong", conNombre("a".repeat(CourseValidator.MAX_NAME_LENGTH + 1)));
    }

    @Test
    void laFechaDeFinNoPuedeSerAnteriorALaDeInicio() {
        assertError("course.invalidDates", conFechas(LUNES.plusDays(7), LUNES));
    }

    @Test
    void elCursoNoPuedeEmpezarAntesDeHoy() {
        assertError("course.pastStartDate", conFechas(HOY.minusDays(1), LUNES));
    }

    @Test
    void elCursoPuedeEmpezarHoy() {
        assertDoesNotThrow(() -> validator.validate(conFechas(HOY, LocalDate.of(2026, 12, 30))));
    }

    @Test
    void hayQueElegirAlMenosUnDia() {
        assertError("course.invalidDays", conDias(EnumSet.noneOf(DayOfWeek.class)));
    }

    @Test
    void elDomingoNoEsUnDiaValido() {
        assertError("course.invalidDays", conDias(EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.SUNDAY)));
    }

    @Test
    void elSabadoEsUnDiaValido() {
        assertDoesNotThrow(() -> validator.validate(conDias(EnumSet.of(DayOfWeek.SATURDAY))));
    }

    @Test
    void siNingunDiaElegidoCaeEntreLasFechasElCursoNoTieneSesiones() {
        // Un solo martes: los días elegidos son lunes y miércoles
        NewCourseDto sinSesiones = conFechas(LUNES.plusDays(1), LUNES.plusDays(1));

        assertError("course.noSessions", sinSesiones);
    }

    @Test
    void laDuracionDebeSerPositiva() {
        assertError("course.invalidDuration", conHorario(LocalTime.of(17, 0), 0));
        assertError("course.invalidDuration", conHorario(LocalTime.of(17, 0), -30));
    }

    @Test
    void laDuracionSoloPuedeSerDeUnaODosHoras() {
        assertError("course.invalidDuration", conHorario(LocalTime.of(17, 0), 30));
        assertError("course.invalidDuration", conHorario(LocalTime.of(17, 0), 90));
        assertError("course.invalidDuration", conHorario(LocalTime.of(17, 0), 180));
        assertDoesNotThrow(() -> validator.validate(conHorario(LocalTime.of(17, 0), 60)));
        assertDoesNotThrow(() -> validator.validate(conHorario(LocalTime.of(17, 0), 120)));
    }

    @Test
    void lasSesionesNoPuedenEmpezarAntesDeLaApertura() {
        assertError("course.outsideClubHours", conHorario(LocalTime.of(7, 59), 60));
    }

    @Test
    void lasSesionesNoPuedenAcabarDespuesDelCierre() {
        assertError("course.outsideClubHours", conHorario(LocalTime.of(21, 30), 60));
    }

    @Test
    void lasSesionesPuedenEmpezarALaAperturaYAcabarAlCierre() {
        assertDoesNotThrow(() -> validator.validate(conHorario(LocalTime.of(8, 0), 60)));
        assertDoesNotThrow(() -> validator.validate(conHorario(LocalTime.of(21, 0), 60)));
    }

    @Test
    void unaSesionDeDosHorasNoPuedeAcabarDespuesDelCierre() {
        assertError("course.outsideClubHours", conHorario(LocalTime.of(21, 30), 120));
    }

    @Test
    void elCursoNecesitaAlMenosUnaPlaza() {
        assertError("course.invalidCapacity", conPlazas(0));
        assertError("course.invalidCapacity", conPlazas(-1));
    }

    private void assertError(String clave, NewCourseDto curso) {
        ValidationException e = assertThrows(ValidationException.class, () -> validator.validate(curso));
        assertEquals(clave, e.getKey());
    }

    private static NewCourseDto curso() {
        return new NewCourseDto("Natacion", LUNES, LocalDate.of(2026, 12, 18), LocalTime.of(17, 0), 60,
                LUNES_Y_MIERCOLES, 10, 1L, 2L);
    }

    private static NewCourseDto conNombre(String nombre) {
        NewCourseDto c = curso();
        return new NewCourseDto(nombre, c.startDate(), c.endDate(), c.startTime(), c.durationMin(), c.days(),
                c.capacity(), c.facilityId(), c.instructorId());
    }

    private static NewCourseDto conFechas(LocalDate inicio, LocalDate fin) {
        NewCourseDto c = curso();
        return new NewCourseDto(c.name(), inicio, fin, c.startTime(), c.durationMin(), c.days(),
                c.capacity(), c.facilityId(), c.instructorId());
    }

    private static NewCourseDto conDias(Set<DayOfWeek> dias) {
        NewCourseDto c = curso();
        return new NewCourseDto(c.name(), c.startDate(), c.endDate(), c.startTime(), c.durationMin(), dias,
                c.capacity(), c.facilityId(), c.instructorId());
    }

    private static NewCourseDto conHorario(LocalTime hora, int duracion) {
        NewCourseDto c = curso();
        return new NewCourseDto(c.name(), c.startDate(), c.endDate(), hora, duracion, c.days(),
                c.capacity(), c.facilityId(), c.instructorId());
    }

    private static NewCourseDto conPlazas(int plazas) {
        NewCourseDto c = curso();
        return new NewCourseDto(c.name(), c.startDate(), c.endDate(), c.startTime(), c.durationMin(), c.days(),
                plazas, c.facilityId(), c.instructorId());
    }
}
