package giis.ips.service.course;

import giis.ips.config.ClubHours;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.absence.AbsenceRequestDto;
import giis.ips.domain.model.absence.AbsenceStatus;
import giis.ips.domain.model.absence.AbsenceType;
import giis.ips.domain.model.course.ClientCourseDto;
import giis.ips.domain.model.course.CourseDto;
import giis.ips.domain.model.course.CourseSchedule;
import giis.ips.domain.model.course.CourseSubscriptionDto;
import giis.ips.domain.model.course.NewCourseDto;
import giis.ips.domain.model.course.SubscriptionStatus;
import giis.ips.domain.model.employee.EmployeeDto;
import giis.ips.domain.model.facility.BookType;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.domain.model.workday.WorkdayDto;
import giis.ips.domain.model.workday.WorkdayType;
import giis.ips.service.absence.AbsenceRequestDao;
import giis.ips.service.facility.FacilityDao;
import giis.ips.service.user.UserDao;
import giis.ips.service.workday.WorkdayDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CourseServiceImplTest {

    // Los tests no deben depender del dia en que se ejecutan (martes)
    private static final LocalDate HOY = LocalDate.of(2026, 10, 27);
    private static final Clock RELOJ = Clock.fixed(
            HOY.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());

    private static final LocalDate INICIO = LocalDate.of(2026, 11, 2); // lunes
    private static final LocalDate FIN = LocalDate.of(2026, 12, 18);
    private static final Set<DayOfWeek> LUNES_Y_MIERCOLES = EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY);

    private static final long CURSO_ID = 5L;
    private static final long INSTALACION_ID = 1L;
    private static final long ENTRENADOR_ID = 2L;
    private static final long CLIENTE_ID = 10L;
    private static final long INSCRIPCION_ID = 100L;

    private static final FacilityDto PISCINA = new FacilityDto(INSTALACION_ID, "Piscina",
            new FacilityTypeDto("POOL", BookType.NONE), 40, null);
    private static final EmployeeDto ENTRENADOR = new EmployeeDto(ENTRENADOR_ID, "11111111H", "Ana", "Perez",
            "ana@example.com", null, null);
    private static final UserDto CLIENTE = new UserDto(CLIENTE_ID, "Carla", "Soto", Role.CLIENT, true);

    @Mock
    private CourseDao courseDao;

    @Mock
    private CourseSubscriptionDao subscriptionDao;

    @Mock
    private FacilityDao facilityDao;

    @Mock
    private UserDao userDao;

    @Mock
    private WorkdayDao workdayDao;

    @Mock
    private AbsenceRequestDao absenceRequestDao;

    private CourseServiceImpl service;

    @BeforeEach
    void setUp() {
        CourseValidator validator = new CourseValidator(new ClubHours(LocalTime.of(8, 0), LocalTime.of(22, 0)), RELOJ);
        service = new CourseServiceImpl(courseDao, subscriptionDao, facilityDao, userDao, workdayDao,
                absenceRequestDao, validator, RELOJ);
    }

    // --- Crear cursos ---

    @Test
    void creaElCursoSiTodoEsValido() throws ApplicationException {
        NewCourseDto curso = cursoNuevo();
        stubInstalacionYEntrenador();
        stubJornada(jornada(LocalTime.of(14, 0), INICIO.minusYears(1), FIN.plusYears(1)));
        stubSinAusencias();
        stubSinOtrosEventos();
        when(courseDao.insert(curso)).thenReturn(7L);

        assertEquals(7L, service.createCourse(curso));
    }

    @Test
    void unCursoInvalidoNoConsultaNada() {
        NewCourseDto sinNombre = new NewCourseDto(" ", INICIO, FIN, LocalTime.of(17, 0), 60, LUNES_Y_MIERCOLES, 10,
                INSTALACION_ID, ENTRENADOR_ID);

        assertError("course.nameRequired", () -> service.createCourse(sinNombre));
        verifyNoInteractions(facilityDao, userDao, workdayDao, absenceRequestDao, courseDao);
    }

    @Test
    void laInstalacionDebeExistir() {
        when(facilityDao.getById(INSTALACION_ID)).thenReturn(Optional.empty());

        assertError("course.facilityNotFound", () -> service.createCourse(cursoNuevo()));
        verify(courseDao, never()).insert(any());
    }

    @Test
    void lasPlazasNoPuedenSuperarElAforoDeLaInstalacion() {
        when(facilityDao.getById(INSTALACION_ID)).thenReturn(Optional.of(PISCINA));

        ValidationException e = assertThrows(ValidationException.class, () -> service.createCourse(conPlazas(41)));

        assertEquals("course.capacityExceedsFacility", e.getKey());
        assertEquals(40, e.getArgs()[0]);
    }

    @Test
    void lasPlazasPuedenIgualarElAforoDeLaInstalacion() throws ApplicationException {
        NewCourseDto curso = conPlazas(40);
        stubInstalacionYEntrenador();
        stubJornada(jornada(LocalTime.of(14, 0), INICIO.minusYears(1), FIN.plusYears(1)));
        stubSinAusencias();
        stubSinOtrosEventos();
        when(courseDao.insert(curso)).thenReturn(7L);

        assertEquals(7L, service.createCourse(curso));
    }

    @Test
    void elEntrenadorDebeExistirYSerEntrenador() {
        when(facilityDao.getById(INSTALACION_ID)).thenReturn(Optional.of(PISCINA));
        when(userDao.getActiveInstructorById(ENTRENADOR_ID)).thenReturn(Optional.empty());

        assertError("course.instructorNotFound", () -> service.createCourse(cursoNuevo()));
        verify(courseDao, never()).insert(any());
    }

    @Test
    void elEntrenadorDebeTenerJornadaEnTodasLasSesiones() {
        stubInstalacionYEntrenador();
        stubJornada();

        assertError("course.instructorNotWorking", () -> service.createCourse(cursoNuevo()));
        verify(courseDao, never()).insert(any());
    }

    @Test
    void laJornadaDelEntrenadorDebeCubrirElHorarioDeLaSesion() {
        stubInstalacionYEntrenador();
        stubJornada(jornada(LocalTime.of(8, 0), INICIO.minusYears(1), FIN.plusYears(1))); // 8:00 a 16:00, clase a las 17:00

        assertError("course.instructorNotWorking", () -> service.createCourse(cursoNuevo()));
    }

    @Test
    void elContratoDelEntrenadorDebeCubrirTodoElCurso() {
        stubInstalacionYEntrenador();
        stubJornada(jornada(LocalTime.of(14, 0), INICIO.minusYears(1), LocalDate.of(2026, 12, 1)));

        ValidationException e = assertThrows(ValidationException.class, () -> service.createCourse(cursoNuevo()));

        assertEquals("course.instructorNotWorking", e.getKey());
        assertEquals(LocalDate.of(2026, 12, 2), e.getArgs()[0]); // primera sesion fuera de contrato
    }

    @Test
    void elEntrenadorNoPuedeTenerUnaAusenciaAprobadaUnDiaConSesion() {
        stubInstalacionYEntrenador();
        stubJornada(jornada(LocalTime.of(14, 0), INICIO.minusYears(1), FIN.plusYears(1)));
        when(absenceRequestDao.findOverlapping(List.of(ENTRENADOR_ID), AbsenceStatus.APPROVED, INICIO, FIN))
                .thenReturn(List.of(ausencia(LocalDate.of(2026, 11, 9), LocalDate.of(2026, 11, 10))));

        ValidationException e = assertThrows(ValidationException.class, () -> service.createCourse(cursoNuevo()));

        assertEquals("course.instructorAbsent", e.getKey());
        assertEquals(LocalDate.of(2026, 11, 9), e.getArgs()[0]);
    }

    @Test
    void unaAusenciaEnUnDiaSinSesionNoImpideCrearElCurso() throws ApplicationException {
        NewCourseDto curso = cursoNuevo();
        stubInstalacionYEntrenador();
        stubJornada(jornada(LocalTime.of(14, 0), INICIO.minusYears(1), FIN.plusYears(1)));
        when(absenceRequestDao.findOverlapping(List.of(ENTRENADOR_ID), AbsenceStatus.APPROVED, INICIO, FIN))
                .thenReturn(List.of(ausencia(LocalDate.of(2026, 11, 10), LocalDate.of(2026, 11, 10)))); // martes
        stubSinOtrosEventos();
        when(courseDao.insert(curso)).thenReturn(7L);

        assertEquals(7L, service.createCourse(curso));
    }

    @Test
    void elEntrenadorNoPuedeImpartirDosCursosALaVez() {
        stubInstalacionYEntrenador();
        stubJornada(jornada(LocalTime.of(14, 0), INICIO.minusYears(1), FIN.plusYears(1)));
        stubSinAusencias();
        when(courseDao.findByInstructorBetween(ENTRENADOR_ID, INICIO, FIN))
                .thenReturn(List.of(curso(1L, "Yoga", LocalTime.of(17, 30), 60, EnumSet.of(DayOfWeek.WEDNESDAY))));

        ValidationException e = assertThrows(ValidationException.class, () -> service.createCourse(cursoNuevo()));

        assertEquals("course.instructorBusy", e.getKey());
        assertEquals("Yoga", e.getArgs()[0]);
    }

    @Test
    void laInstalacionNoPuedeTenerDosCursosALaVez() {
        stubInstalacionYEntrenador();
        stubJornada(jornada(LocalTime.of(14, 0), INICIO.minusYears(1), FIN.plusYears(1)));
        stubSinAusencias();
        when(courseDao.findByInstructorBetween(ENTRENADOR_ID, INICIO, FIN)).thenReturn(List.of());
        when(courseDao.findByFacilityBetween(INSTALACION_ID, INICIO, FIN))
                .thenReturn(List.of(curso(1L, "Aquagym", LocalTime.of(16, 30), 60, LUNES_Y_MIERCOLES)));

        ValidationException e = assertThrows(ValidationException.class, () -> service.createCourse(cursoNuevo()));

        assertEquals("course.facilityBusy", e.getKey());
        assertEquals("Aquagym", e.getArgs()[0]);
    }

    @Test
    void otroCursoEnOtroDiaOEnOtraHoraNoImpideCrearElCurso() throws ApplicationException {
        NewCourseDto curso = cursoNuevo();
        stubInstalacionYEntrenador();
        stubJornada(jornada(LocalTime.of(14, 0), INICIO.minusYears(1), FIN.plusYears(1)));
        stubSinAusencias();
        when(courseDao.findByInstructorBetween(ENTRENADOR_ID, INICIO, FIN))
                .thenReturn(List.of(curso(1L, "Yoga", LocalTime.of(18, 0), 60, LUNES_Y_MIERCOLES))); // empieza al acabar
        when(courseDao.findByFacilityBetween(INSTALACION_ID, INICIO, FIN))
                .thenReturn(List.of(curso(2L, "Aquagym", LocalTime.of(17, 0), 60, EnumSet.of(DayOfWeek.TUESDAY))));
        when(courseDao.insert(curso)).thenReturn(7L);

        assertEquals(7L, service.createCourse(curso));
    }

    // --- Listados ---

    @Test
    void listCoursesDevuelveTodosLosCursos() {
        List<CourseDto> cursos = List.of(curso(1L, "Yoga", LocalTime.of(10, 0), 60, LUNES_Y_MIERCOLES));
        when(courseDao.findAll()).thenReturn(cursos);

        assertEquals(cursos, service.listCourses());
    }

    @Test
    void listOpenCoursesNoIncluyeLosCursosTerminados() {
        CourseDto terminado = cursoConFechas(1L, HOY.minusMonths(3), HOY.minusDays(1));
        CourseDto terminaHoy = cursoConFechas(2L, HOY.minusMonths(1), HOY);
        CourseDto futuro = cursoConFechas(3L, HOY.plusDays(7), HOY.plusMonths(2));
        when(courseDao.findAll()).thenReturn(List.of(terminado, terminaHoy, futuro));

        assertEquals(List.of(terminaHoy, futuro), service.listOpenCourses());
    }

    @Test
    void listInstructorsDevuelveLosEntrenadoresActivos() {
        when(userDao.getActiveInstructors()).thenReturn(List.of(ENTRENADOR));

        assertEquals(List.of(ENTRENADOR), service.listInstructors());
    }

    // --- Inscribirse ---

    @Test
    void siQuedaPlazaLibreElClienteEntraConPlaza() throws ApplicationException {
        stubCursoBloqueado(cursoOcupado(1, 0));
        stubCliente();
        when(subscriptionDao.findCurrent(CURSO_ID, CLIENTE_ID)).thenReturn(Optional.empty());

        assertEquals(SubscriptionStatus.ACTIVE, service.enroll(CURSO_ID, CLIENTE_ID));
        verify(subscriptionDao).insert(CURSO_ID, CLIENTE_ID, SubscriptionStatus.ACTIVE);
    }

    @Test
    void siElCursoEstaLlenoElClienteEntraEnLaListaDeEspera() throws ApplicationException {
        stubCursoBloqueado(cursoOcupado(2, 0));
        stubCliente();
        when(subscriptionDao.findCurrent(CURSO_ID, CLIENTE_ID)).thenReturn(Optional.empty());

        assertEquals(SubscriptionStatus.WAITLIST, service.enroll(CURSO_ID, CLIENTE_ID));
        verify(subscriptionDao).insert(CURSO_ID, CLIENTE_ID, SubscriptionStatus.WAITLIST);
    }

    @Test
    void siHayAlguienEsperandoElClienteNoSeSaltaLaCola() throws ApplicationException {
        stubCursoBloqueado(cursoOcupado(1, 1));
        stubCliente();
        when(subscriptionDao.findCurrent(CURSO_ID, CLIENTE_ID)).thenReturn(Optional.empty());

        assertEquals(SubscriptionStatus.WAITLIST, service.enroll(CURSO_ID, CLIENTE_ID));
    }

    @Test
    void elCursoDebeExistirParaInscribirse() {
        when(courseDao.findByIdForUpdate(CURSO_ID)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.enroll(CURSO_ID, CLIENTE_ID));
        verifyNoInteractions(subscriptionDao);
    }

    @Test
    void soloLosClientesActivosPuedenInscribirse() {
        stubCursoBloqueado(cursoOcupado(0, 0));
        when(userDao.getById(CLIENTE_ID)).thenReturn(Optional.of(new UserDto(CLIENTE_ID, "Ana", "Perez", Role.EMPLOYEE, true)));

        assertThrows(NotFoundException.class, () -> service.enroll(CURSO_ID, CLIENTE_ID));
        verify(subscriptionDao, never()).insert(anyLong(), anyLong(), any());
    }

    @Test
    void unClienteInactivoNoPuedeInscribirse() {
        stubCursoBloqueado(cursoOcupado(0, 0));
        when(userDao.getById(CLIENTE_ID)).thenReturn(Optional.of(new UserDto(CLIENTE_ID, "Carla", "Soto", Role.CLIENT, false)));

        assertThrows(NotFoundException.class, () -> service.enroll(CURSO_ID, CLIENTE_ID));
    }

    @Test
    void noSePuedeUnirseAUnCursoTerminado() {
        stubCursoBloqueado(new CourseDto(CURSO_ID, "Natacion",
                new CourseSchedule(HOY.minusMonths(2), HOY.minusDays(1), LocalTime.of(17, 0), 60, LUNES_Y_MIERCOLES),
                2, INSTALACION_ID, "Piscina", ENTRENADOR_ID, "Ana Perez", 0, 0));
        stubCliente();

        assertError("course.ended", () -> service.enroll(CURSO_ID, CLIENTE_ID));
        verify(subscriptionDao, never()).insert(anyLong(), anyLong(), any());
    }

    @Test
    void noSePuedeInscribirDosVecesEnElMismoCurso() {
        stubCursoBloqueado(cursoOcupado(0, 0));
        stubCliente();
        when(subscriptionDao.findCurrent(CURSO_ID, CLIENTE_ID))
                .thenReturn(Optional.of(inscripcion(SubscriptionStatus.WAITLIST)));

        assertError("course.alreadySubscribed", () -> service.enroll(CURSO_ID, CLIENTE_ID));
        verify(subscriptionDao, never()).insert(anyLong(), anyLong(), any());
    }

    // --- Darse de baja ---

    @Test
    void alDejarUnaPlazaEntraElPrimeroDeLaListaDeEspera() throws ApplicationException {
        CourseSubscriptionDto siguiente = new CourseSubscriptionDto(101L, CURSO_ID, 11L, SubscriptionStatus.WAITLIST,
                LocalDateTime.of(2026, 10, 1, 10, 0), null);
        stubCursoBloqueado(cursoOcupado(2, 1));
        when(subscriptionDao.findCurrent(CURSO_ID, CLIENTE_ID)).thenReturn(Optional.of(inscripcion(SubscriptionStatus.ACTIVE)));
        when(subscriptionDao.cancel(INSCRIPCION_ID)).thenReturn(true);
        when(subscriptionDao.findFirstWaiting(CURSO_ID)).thenReturn(Optional.of(siguiente));
        when(subscriptionDao.activate(101L)).thenReturn(true);

        service.unsubscribe(CURSO_ID, CLIENTE_ID);

        verify(subscriptionDao).cancel(INSCRIPCION_ID);
        verify(subscriptionDao).activate(101L);
    }

    @Test
    void sinListaDeEsperaLaPlazaQuedaLibre() throws ApplicationException {
        stubCursoBloqueado(cursoOcupado(2, 0));
        when(subscriptionDao.findCurrent(CURSO_ID, CLIENTE_ID)).thenReturn(Optional.of(inscripcion(SubscriptionStatus.ACTIVE)));
        when(subscriptionDao.cancel(INSCRIPCION_ID)).thenReturn(true);
        when(subscriptionDao.findFirstWaiting(CURSO_ID)).thenReturn(Optional.empty());

        service.unsubscribe(CURSO_ID, CLIENTE_ID);

        verify(subscriptionDao, never()).activate(anyLong());
    }

    @Test
    void salirDeLaListaDeEsperaNoLiberaPlaza() throws ApplicationException {
        stubCursoBloqueado(cursoOcupado(2, 2));
        when(subscriptionDao.findCurrent(CURSO_ID, CLIENTE_ID)).thenReturn(Optional.of(inscripcion(SubscriptionStatus.WAITLIST)));
        when(subscriptionDao.cancel(INSCRIPCION_ID)).thenReturn(true);

        service.unsubscribe(CURSO_ID, CLIENTE_ID);

        verify(subscriptionDao, never()).findFirstWaiting(anyLong());
        verify(subscriptionDao, never()).activate(anyLong());
    }

    @Test
    void elCursoDebeExistirParaDarseDeBaja() {
        when(courseDao.findByIdForUpdate(CURSO_ID)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.unsubscribe(CURSO_ID, CLIENTE_ID));
    }

    @Test
    void noSePuedeDarDeBajaQuienNoEstaInscrito() {
        stubCursoBloqueado(cursoOcupado(1, 0));
        when(subscriptionDao.findCurrent(CURSO_ID, CLIENTE_ID)).thenReturn(Optional.empty());

        assertError("course.notSubscribed", () -> service.unsubscribe(CURSO_ID, CLIENTE_ID));
        verify(subscriptionDao, never()).cancel(anyLong());
    }

    @Test
    void siLaBajaYaNoSePuedeAplicarEsUnErrorYNoSePromociona() {
        stubCursoBloqueado(cursoOcupado(2, 1));
        when(subscriptionDao.findCurrent(CURSO_ID, CLIENTE_ID)).thenReturn(Optional.of(inscripcion(SubscriptionStatus.ACTIVE)));
        when(subscriptionDao.cancel(INSCRIPCION_ID)).thenReturn(false);

        assertError("course.notSubscribed", () -> service.unsubscribe(CURSO_ID, CLIENTE_ID));
        verify(subscriptionDao, never()).findFirstWaiting(anyLong());
    }

    // --- Mis cursos ---

    @Test
    void listMineIndicaElPuestoSoloALosQueEstanEnEspera() {
        CourseSubscriptionDto conPlaza = new CourseSubscriptionDto(1L, 5L, CLIENTE_ID, SubscriptionStatus.ACTIVE,
                LocalDateTime.of(2026, 10, 1, 10, 0), null);
        CourseSubscriptionDto enEspera = new CourseSubscriptionDto(2L, 6L, CLIENTE_ID, SubscriptionStatus.WAITLIST,
                LocalDateTime.of(2026, 10, 2, 10, 0), null);
        CourseDto cursoConPlaza = cursoConFechas(5L, INICIO, FIN);
        CourseDto cursoEnEspera = cursoConFechas(6L, INICIO, FIN);
        when(subscriptionDao.findCurrentByClient(CLIENTE_ID)).thenReturn(List.of(conPlaza, enEspera));
        when(courseDao.findById(5L)).thenReturn(Optional.of(cursoConPlaza));
        when(courseDao.findById(6L)).thenReturn(Optional.of(cursoEnEspera));
        when(subscriptionDao.waitlistPosition(enEspera)).thenReturn(3);

        List<ClientCourseDto> mios = service.listMine(CLIENTE_ID);

        assertEquals(List.of(
                new ClientCourseDto(cursoConPlaza, SubscriptionStatus.ACTIVE, null),
                new ClientCourseDto(cursoEnEspera, SubscriptionStatus.WAITLIST, 3)), mios);
        assertNull(mios.get(0).waitlistPosition());
    }

    // --- Utilidades ---

    private void assertError(String clave, ThrowingCall llamada) {
        ApplicationException e = assertThrows(ApplicationException.class, llamada::run);
        assertEquals(clave, e.getKey());
    }

    private interface ThrowingCall {
        void run() throws ApplicationException;
    }

    private void stubInstalacionYEntrenador() {
        when(facilityDao.getById(INSTALACION_ID)).thenReturn(Optional.of(PISCINA));
        when(userDao.getActiveInstructorById(ENTRENADOR_ID)).thenReturn(Optional.of(ENTRENADOR));
    }

    private void stubJornada(WorkdayDto... jornadas) {
        when(workdayDao.getActiveBetween(List.of(ENTRENADOR_ID), INICIO, FIN)).thenReturn(List.of(jornadas));
    }

    private void stubSinAusencias() {
        when(absenceRequestDao.findOverlapping(List.of(ENTRENADOR_ID), AbsenceStatus.APPROVED, INICIO, FIN))
                .thenReturn(List.of());
    }

    private void stubSinOtrosEventos() {
        when(courseDao.findByInstructorBetween(ENTRENADOR_ID, INICIO, FIN)).thenReturn(List.of());
        when(courseDao.findByFacilityBetween(INSTALACION_ID, INICIO, FIN)).thenReturn(List.of());
    }

    private void stubCursoBloqueado(CourseDto curso) {
        when(courseDao.findByIdForUpdate(CURSO_ID)).thenReturn(Optional.of(curso));
    }

    private void stubCliente() {
        when(userDao.getById(CLIENTE_ID)).thenReturn(Optional.of(CLIENTE));
    }

    private static NewCourseDto cursoNuevo() {
        return conPlazas(10);
    }

    private static NewCourseDto conPlazas(int plazas) {
        return new NewCourseDto("Natacion", INICIO, FIN, LocalTime.of(17, 0), 60, LUNES_Y_MIERCOLES, plazas,
                INSTALACION_ID, ENTRENADOR_ID);
    }

    /** Jornada completa (8 horas) de lunes a sabado. */
    private static WorkdayDto jornada(LocalTime inicio, LocalDate inicioContrato, LocalDate finContrato) {
        return new WorkdayDto(1L, WorkdayType.FULL_TIME, inicioContrato, finContrato, inicio,
                EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.SATURDAY), ENTRENADOR_ID);
    }

    private static AbsenceRequestDto ausencia(LocalDate inicio, LocalDate fin) {
        return new AbsenceRequestDto(1L, AbsenceType.VACATION, inicio, fin, 2, AbsenceStatus.APPROVED, null,
                LocalDateTime.of(2026, 10, 1, 9, 0), LocalDateTime.of(2026, 10, 2, 9, 0), ENTRENADOR_ID, 1L);
    }

    private static CourseDto curso(long id, String nombre, LocalTime hora, int duracion, Set<DayOfWeek> dias) {
        return new CourseDto(id, nombre, new CourseSchedule(INICIO, FIN, hora, duracion, dias), 10,
                INSTALACION_ID, "Piscina", ENTRENADOR_ID, "Ana Perez", 0, 0);
    }

    private static CourseDto cursoConFechas(long id, LocalDate inicio, LocalDate fin) {
        return new CourseDto(id, "Curso " + id, new CourseSchedule(inicio, fin, LocalTime.of(17, 0), 60, LUNES_Y_MIERCOLES),
                10, INSTALACION_ID, "Piscina", ENTRENADOR_ID, "Ana Perez", 0, 0);
    }

    /** Curso de 2 plazas, en marcha, con las inscripciones indicadas. */
    private static CourseDto cursoOcupado(int inscritos, int enEspera) {
        return new CourseDto(CURSO_ID, "Natacion",
                new CourseSchedule(HOY.minusDays(7), HOY.plusMonths(1), LocalTime.of(17, 0), 60, LUNES_Y_MIERCOLES),
                2, INSTALACION_ID, "Piscina", ENTRENADOR_ID, "Ana Perez", inscritos, enEspera);
    }

    private static CourseSubscriptionDto inscripcion(SubscriptionStatus estado) {
        return new CourseSubscriptionDto(INSCRIPCION_ID, CURSO_ID, CLIENTE_ID, estado,
                LocalDateTime.of(2026, 10, 1, 10, 0), null);
    }
}
