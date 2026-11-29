package giis.ips.service.course;

import giis.ips.domain.model.audit.AuditAction;
import giis.ips.domain.model.audit.AuditActor;
import giis.ips.domain.model.audit.AuditDetails;
import giis.ips.service.audit.AuditLog;
import giis.ips.config.ClubHours;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.absence.AbsenceRequestDto;
import giis.ips.domain.model.absence.AbsenceStatus;
import giis.ips.domain.model.absence.AbsenceType;
import giis.ips.domain.model.booking.CancelledBookingDto;
import giis.ips.domain.model.course.ClientCourseDto;
import giis.ips.domain.model.course.Course;
import giis.ips.domain.model.course.CourseDto;
import giis.ips.domain.model.course.CourseSchedule;
import giis.ips.domain.model.course.CourseSubscriptionDto;
import giis.ips.domain.model.course.EnrollmentCount;
import giis.ips.domain.model.course.NewCourseDto;
import giis.ips.domain.model.course.SeatAvailability;
import giis.ips.domain.model.course.SubscriptionStatus;
import giis.ips.domain.model.employee.EmployeeDto;
import giis.ips.domain.model.facility.BookType;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.repair.RepairOrderDto;
import giis.ips.domain.model.user.UserDto;
import giis.ips.domain.model.workday.WorkdayDto;
import giis.ips.domain.model.workday.WorkdayType;
import giis.ips.service.absence.AbsenceRequestDao;
import giis.ips.service.booking.BookingService;
import giis.ips.service.facility.FacilityDao;
import giis.ips.service.rental.RentalDao;
import giis.ips.service.repair.RepairOrderDao;
import giis.ips.service.client.ClientDao;
import giis.ips.service.employee.EmployeeDao;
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
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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
            new FacilityTypeDto("POOL", BookType.INDIVIDUAL), 40, null);
    private static final FacilityDto PISCINA_COMPARTIDA = new FacilityDto(INSTALACION_ID, "Piscina",
            new FacilityTypeDto("POOL", BookType.INDIVIDUAL, true), 40, null);
    private static final EmployeeDto ENTRENADOR = new EmployeeDto(ENTRENADOR_ID, "11111111H", "Ana", "Perez",
            "ana@example.com", null, null);

    @Mock
    private AuditLog auditLog;

    @Mock
    private CourseDao courseDao;

    @Mock
    private CourseSubscriptionDao subscriptionDao;

    @Mock
    private FacilityDao facilityDao;

    @Mock
    private EmployeeDao employeeDao;

    @Mock
    private UserDao userDao;

    @Mock
    private ClientDao clientDao;

    @Mock
    private WorkdayDao workdayDao;

    @Mock
    private AbsenceRequestDao absenceRequestDao;

    @Mock
    private RepairOrderDao repairOrderDao;

    @Mock
    private BookingService bookingService;

    @Mock
    private RentalDao rentalDao;

    private CourseServiceImpl service;

    @BeforeEach
    void setUp() {
        CourseValidator validator = new CourseValidator(new ClubHours(LocalTime.of(8, 0), LocalTime.of(22, 0)), RELOJ);
        service = new CourseServiceImpl(courseDao, subscriptionDao, facilityDao, employeeDao, userDao, clientDao, workdayDao,
                absenceRequestDao, repairOrderDao, bookingService, rentalDao, validator, RELOJ, auditLog);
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

        assertEquals(7L, service.createCourse(curso).id());
    }

    @Test
    void alCrearElCursoCancelaLasReservasQueCoincidenYLasDevuelve() throws ApplicationException {
        NewCourseDto curso = cursoNuevo();
        stubInstalacionYEntrenador();
        stubJornada(jornada(LocalTime.of(14, 0), INICIO.minusYears(1), FIN.plusYears(1)));
        stubSinAusencias();
        stubSinOtrosEventos();
        when(courseDao.insert(curso)).thenReturn(7L);
        List<CancelledBookingDto> canceladas = List.of(
                new CancelledBookingDto("Alberto Suárez", "Piscina", INICIO.atTime(17, 0)));
        when(bookingService.cancelForCourse(7L, INSTALACION_ID, curso.schedule())).thenReturn(canceladas);

        assertEquals(canceladas, service.createCourse(curso).cancelledBookings());
    }

    @Test
    void noSeCreaUnCursoConSesionesEnUnDiaAlquiladoAUnaEmpresa() {
        stubInstalacionYEntrenador();
        stubJornada(jornada(LocalTime.of(14, 0), INICIO.minusYears(1), FIN.plusYears(1)));
        stubSinAusencias();
        stubSinOtrosEventos();
        // El martes 3 no tiene sesión (lunes y miércoles); el miércoles 4 sí
        LocalDate miercoles = INICIO.plusDays(2);
        when(rentalDao.findActiveDatesBetween(INSTALACION_ID, INICIO, FIN))
                .thenReturn(List.of(INICIO.plusDays(1), miercoles));

        ValidationException e = assertThrows(ValidationException.class, () -> service.createCourse(cursoNuevo()));
        assertEquals("course.facilityRented", e.getKey());
        assertEquals(miercoles, e.getArgs()[0]);
        verify(courseDao, never()).insert(any());
        verifyNoInteractions(bookingService);
    }

    @Test
    void unDiaAlquiladoSinSesionesNoImpideCrearElCurso() throws ApplicationException {
        NewCourseDto curso = cursoNuevo();
        stubInstalacionYEntrenador();
        stubJornada(jornada(LocalTime.of(14, 0), INICIO.minusYears(1), FIN.plusYears(1)));
        stubSinAusencias();
        stubSinOtrosEventos();
        when(rentalDao.findActiveDatesBetween(INSTALACION_ID, INICIO, FIN)).thenReturn(List.of(INICIO.plusDays(1)));
        when(courseDao.insert(curso)).thenReturn(7L);

        assertEquals(7L, service.createCourse(curso).id());
    }

    @Test
    void unCursoQueNoSePuedeCrearNoCancelaReservas() {
        when(facilityDao.getById(INSTALACION_ID)).thenReturn(Optional.empty());

        assertError("course.facilityNotFound", () -> service.createCourse(cursoNuevo()));
        verifyNoInteractions(bookingService);
    }

    @Test
    void unCursoInvalidoNoConsultaNada() {
        NewCourseDto sinNombre = new NewCourseDto(" ", INICIO, FIN, LocalTime.of(17, 0), 60, LUNES_Y_MIERCOLES, 10,
                INSTALACION_ID, ENTRENADOR_ID);

        assertError("course.nameRequired", () -> service.createCourse(sinNombre));
        verifyNoInteractions(facilityDao, employeeDao, userDao, clientDao, workdayDao, absenceRequestDao, courseDao);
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

        assertEquals(7L, service.createCourse(curso).id());
    }

    @Test
    void elEntrenadorDebeExistirYSerEntrenador() {
        when(facilityDao.getById(INSTALACION_ID)).thenReturn(Optional.of(PISCINA));
        when(employeeDao.getActiveInstructorById(ENTRENADOR_ID)).thenReturn(Optional.empty());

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

        assertEquals(7L, service.createCourse(curso).id());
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

    private static Course cursoDeUnDia(long id, String nombre, LocalDate dia, LocalTime hora, int duracion) {
        return new Course(id, nombre, new CourseSchedule(dia, dia, hora, duracion, EnumSet.of(dia.getDayOfWeek())), 10,
                INSTALACION_ID, ENTRENADOR_ID);
    }

    private void stubOrdenesDelPeriodo(RepairOrderDto... ordenes) {
        when(repairOrderDao.findBlockingBetween(INSTALACION_ID, INICIO.atStartOfDay(), FIN.plusDays(1).atStartOfDay()))
                .thenReturn(List.of(ordenes));
    }

    @Test
    void lasSesionesCanceladasDelEntrenadorNoLeImpidenImpartirOtroCurso() throws ApplicationException {
        NewCourseDto curso = cursoNuevo();
        LocalDate miercoles = INICIO.plusDays(2);
        Course yoga = cursoDeUnDia(1L, "Yoga", miercoles, LocalTime.of(17, 30), 60);
        stubInstalacionYEntrenador();
        stubJornada(jornada(LocalTime.of(14, 0), INICIO.minusYears(1), FIN.plusYears(1)));
        stubSinAusencias();
        when(courseDao.findByInstructorBetween(ENTRENADOR_ID, INICIO, FIN)).thenReturn(List.of(yoga));
        when(courseDao.findByFacilityBetween(INSTALACION_ID, INICIO, FIN)).thenReturn(List.of());
        stubOrdenesDelPeriodo(ordenDeReparacion(miercoles.atTime(18, 0), miercoles.atTime(18, 30)));
        when(courseDao.insert(curso)).thenReturn(7L);

        assertEquals(7L, service.createCourse(curso).id());
    }

    @Test
    void siSoloSeCancelaAlgunaSesionDelEntrenadorSigueOcupado() {
        LocalDate miercoles = INICIO.plusDays(2);
        Course yoga = curso(1L, "Yoga", LocalTime.of(17, 30), 60, EnumSet.of(DayOfWeek.WEDNESDAY));
        stubInstalacionYEntrenador();
        stubJornada(jornada(LocalTime.of(14, 0), INICIO.minusYears(1), FIN.plusYears(1)));
        stubSinAusencias();
        when(courseDao.findByInstructorBetween(ENTRENADOR_ID, INICIO, FIN)).thenReturn(List.of(yoga));
        stubOrdenesDelPeriodo(ordenDeReparacion(miercoles.atTime(18, 0), miercoles.atTime(18, 30)));

        ValidationException e = assertThrows(ValidationException.class, () -> service.createCourse(cursoNuevo()));

        assertEquals("course.instructorBusy", e.getKey());
    }

    @Test
    void lasSesionesCanceladasDeLaInstalacionNoLeImpidenAcogerOtroCurso() throws ApplicationException {
        NewCourseDto curso = cursoNuevo();
        Course aquagym = cursoDeUnDia(1L, "Aquagym", INICIO, LocalTime.of(16, 30), 60);
        stubInstalacionYEntrenador();
        stubJornada(jornada(LocalTime.of(14, 0), INICIO.minusYears(1), FIN.plusYears(1)));
        stubSinAusencias();
        when(courseDao.findByInstructorBetween(ENTRENADOR_ID, INICIO, FIN)).thenReturn(List.of());
        when(courseDao.findByFacilityBetween(INSTALACION_ID, INICIO, FIN)).thenReturn(List.of(aquagym));
        stubOrdenesDelPeriodo(ordenDeReparacion(INICIO.atTime(16, 0), INICIO.atTime(17, 0)));
        when(courseDao.insert(curso)).thenReturn(7L);

        assertEquals(7L, service.createCourse(curso).id());
    }

    @Test
    void siLaOrdenYaNoBloqueaLaSesionLaInstalacionSigueOcupada() {
        Course aquagym = cursoDeUnDia(1L, "Aquagym", INICIO, LocalTime.of(16, 30), 60);
        stubInstalacionYEntrenador();
        stubJornada(jornada(LocalTime.of(14, 0), INICIO.minusYears(1), FIN.plusYears(1)));
        stubSinAusencias();
        when(courseDao.findByInstructorBetween(ENTRENADOR_ID, INICIO, FIN)).thenReturn(List.of());
        when(courseDao.findByFacilityBetween(INSTALACION_ID, INICIO, FIN)).thenReturn(List.of(aquagym));
        stubOrdenesDelPeriodo(ordenDeReparacion(INICIO.atTime(15, 0), INICIO.atTime(16, 0)));

        ValidationException e = assertThrows(ValidationException.class, () -> service.createCourse(cursoNuevo()));

        assertEquals("course.facilityBusy", e.getKey());
    }

    @Test
    void lasPlazasLibresNoCuentanLasSesionesCanceladas() throws ApplicationException {
        Course aquagym = cursoDeUnDia(1L, "Aquagym", INICIO, LocalTime.of(16, 30), 60);
        when(facilityDao.getById(INSTALACION_ID)).thenReturn(Optional.of(PISCINA_COMPARTIDA));
        when(courseDao.findByFacilityBetween(INSTALACION_ID, INICIO, FIN)).thenReturn(List.of(aquagym));
        stubOrdenesDelPeriodo(ordenDeReparacion(INICIO.atTime(16, 0), INICIO.atTime(17, 0)));

        SeatAvailability plazas = service.availableSeats(INSTALACION_ID, horarioNuevo());

        assertEquals(new SeatAvailability(40, 40, List.of()), plazas);
    }

    private static RepairOrderDto ordenDeReparacion(LocalDateTime inicio, LocalDateTime fin) {
        return new RepairOrderDto(1L, 3L, INSTALACION_ID, 9L, "Cambiar el cristal", 2, inicio.minusDays(1), inicio, fin,
                null, null);
    }

    private void stubOrdenesEnLaInstalacion(RepairOrderDto... ordenes) {
        stubInstalacionYEntrenador();
        stubJornada(jornada(LocalTime.of(14, 0), INICIO.minusYears(1), FIN.plusYears(1)));
        stubSinAusencias();
        stubSinOtrosEventos();
        when(repairOrderDao.findBlockingBetween(INSTALACION_ID, INICIO.atStartOfDay(), FIN.plusDays(1).atStartOfDay()))
                .thenReturn(List.of(ordenes));
    }

    @Test
    void noSeCreaUnCursoSiUnaSesionCoincideConUnaOrdenDeReparacion() {
        stubOrdenesEnLaInstalacion(ordenDeReparacion(INICIO.plusDays(7).atTime(16, 0), INICIO.plusDays(7).atTime(18, 0)));

        ValidationException e = assertThrows(ValidationException.class, () -> service.createCourse(cursoNuevo()));

        assertEquals("course.underRepair", e.getKey());
        verify(courseDao, never()).insert(any());
    }

    @Test
    void seCreaElCursoSiLaOrdenDeReparacionCaeFueraDeSusSesiones() throws ApplicationException {
        NewCourseDto curso = cursoNuevo();
        stubOrdenesEnLaInstalacion(
                ordenDeReparacion(INICIO.plusDays(1).atTime(16, 0), INICIO.plusDays(1).atTime(20, 0)),
                ordenDeReparacion(INICIO.plusDays(7).atTime(18, 0), INICIO.plusDays(7).atTime(20, 0)));
        when(courseDao.insert(curso)).thenReturn(7L);

        assertEquals(7L, service.createCourse(curso).id());
    }

    @Test
    void unaOrdenDeReparacionAfectaSoloALasSesionesQueCoinciden() {
        LocalDateTime desde = INICIO.atTime(16, 0);
        LocalDateTime hasta = INICIO.plusDays(2).atTime(17, 30);
        when(courseDao.findByFacilityBetween(INSTALACION_ID, INICIO, INICIO.plusDays(2)))
                .thenReturn(List.of(curso(1L, "Aquagym", LocalTime.of(17, 0), 60, LUNES_Y_MIERCOLES)));

        assertEquals(2, service.countSessionsAffectedByRepair(INSTALACION_ID, desde, hasta));
    }

    @Test
    void unaSesionQueEmpiezaJustoAlTerminarLaOrdenNoSeCancela() {
        LocalDateTime desde = INICIO.atTime(16, 0);
        LocalDateTime hasta = INICIO.plusDays(2).atTime(17, 0);
        when(courseDao.findByFacilityBetween(INSTALACION_ID, INICIO, INICIO.plusDays(2)))
                .thenReturn(List.of(curso(1L, "Aquagym", LocalTime.of(17, 0), 60, LUNES_Y_MIERCOLES)));

        assertEquals(1, service.countSessionsAffectedByRepair(INSTALACION_ID, desde, hasta));
    }

    @Test
    void alAmpliarUnaOrdenSoloSeCuentanLasSesionesQueEmpiezanEnElTramoNuevo() {
        LocalDateTime finAnterior = INICIO.atTime(17, 30);
        LocalDateTime nuevoFin = INICIO.plusDays(2).atTime(17, 30);
        when(courseDao.findByFacilityBetween(INSTALACION_ID, INICIO, INICIO.plusDays(2)))
                .thenReturn(List.of(curso(1L, "Aquagym", LocalTime.of(17, 0), 60, LUNES_Y_MIERCOLES)));

        assertEquals(1, service.countSessionsAffectedByExtension(INSTALACION_ID, finAnterior, nuevoFin));
    }

    @Test
    void siNingunaSesionCoincideNoSeCancelaNada() {
        LocalDateTime desde = INICIO.plusDays(1).atTime(10, 0);
        LocalDateTime hasta = INICIO.plusDays(1).atTime(20, 0);
        when(courseDao.findByFacilityBetween(INSTALACION_ID, INICIO.plusDays(1), INICIO.plusDays(1)))
                .thenReturn(List.of(curso(1L, "Aquagym", LocalTime.of(17, 0), 60, LUNES_Y_MIERCOLES)));

        assertEquals(0, service.countSessionsAffectedByRepair(INSTALACION_ID, desde, hasta));
    }

    @Test
    void lasSesionesCanceladasSonLasQueCoincidenConUnaOrdenQueBloquea() {
        Course aquagym = curso(1L, "Aquagym", LocalTime.of(17, 0), 60, LUNES_Y_MIERCOLES);
        LocalDate domingo = INICIO.plusDays(6);
        when(repairOrderDao.findBlockingBetween(INSTALACION_ID, INICIO.atStartOfDay(), domingo.plusDays(1).atStartOfDay()))
                .thenReturn(List.of(ordenDeReparacion(INICIO.atTime(16, 0), INICIO.plusDays(2).atTime(17, 30))));
        when(courseDao.findByFacilityBetween(INSTALACION_ID, INICIO, domingo)).thenReturn(List.of(aquagym));

        assertEquals(Map.of(1L, Set.of(INICIO, INICIO.plusDays(2))),
                service.listCancelledSessions(INSTALACION_ID, INICIO, domingo));
    }

    @Test
    void siLaOrdenSeCerroAntesDeLaSesionEstaYaNoEstaCancelada() {
        Course aquagym = curso(1L, "Aquagym", LocalTime.of(17, 0), 60, LUNES_Y_MIERCOLES);
        LocalDate domingo = INICIO.plusDays(6);
        RepairOrderDto cerrada = new RepairOrderDto(1L, 3L, INSTALACION_ID, 9L, "Cambiar el cristal", 48,
                INICIO.minusDays(1).atStartOfDay(), INICIO.atTime(16, 0), INICIO.plusDays(3).atTime(16, 0),
                INICIO.plusDays(1).atTime(9, 0), 9L);
        when(repairOrderDao.findBlockingBetween(INSTALACION_ID, INICIO.atStartOfDay(), domingo.plusDays(1).atStartOfDay()))
                .thenReturn(List.of(cerrada));
        when(courseDao.findByFacilityBetween(INSTALACION_ID, INICIO, domingo)).thenReturn(List.of(aquagym));

        assertEquals(Map.of(1L, Set.of(INICIO)), service.listCancelledSessions(INSTALACION_ID, INICIO, domingo));
    }

    @Test
    void sinOrdenesNoHaySesionesCanceladas() {
        LocalDate domingo = INICIO.plusDays(6);
        when(repairOrderDao.findBlockingBetween(INSTALACION_ID, INICIO.atStartOfDay(), domingo.plusDays(1).atStartOfDay()))
                .thenReturn(List.of());

        assertEquals(Map.of(), service.listCancelledSessions(INSTALACION_ID, INICIO, domingo));
        verifyNoInteractions(courseDao);
    }

    @Test
    void variosCursosPuedenCompartirUnaInstalacionSiSuTipoLoAdmiteYCabenLasPlazas() throws ApplicationException {
        NewCourseDto curso = cursoNuevo(); // 10 plazas
        stubCompartidaConCursos(cursoConPlazas(1L, "Aquagym", LocalTime.of(17, 0), 60, LUNES_Y_MIERCOLES, 30));
        when(courseDao.insert(curso)).thenReturn(7L);

        assertEquals(7L, service.createCourse(curso).id());
    }

    @Test
    void siLasPlazasDeLosCursosQueCoincidenSuperanElAforoSeRechaza() {
        stubCompartidaConCursos(cursoConPlazas(1L, "Aquagym", LocalTime.of(17, 0), 60, LUNES_Y_MIERCOLES, 31));

        ValidationException e = assertThrows(ValidationException.class, () -> service.createCourse(cursoNuevo()));

        assertEquals("course.facilityCapacityExceeded", e.getKey());
        assertEquals(INICIO, e.getArgs()[0]);
        assertEquals(LocalTime.of(17, 0), e.getArgs()[1]);
        assertEquals(40, e.getArgs()[2]);
        verify(courseDao, never()).insert(any());
    }

    @Test
    void soloSeSumanLasPlazasDeLosCursosQueEstanALaVez() throws ApplicationException {
        NewCourseDto curso = cursoNuevo(); // de 17:00 a 18:00, 10 plazas
        // El primero acaba a las 17:30 y el segundo empieza a esa hora: nunca coinciden los tres
        stubCompartidaConCursos(
                cursoConPlazas(1L, "Aquagym", LocalTime.of(16, 0), 90, LUNES_Y_MIERCOLES, 30),
                cursoConPlazas(2L, "Natacion avanzada", LocalTime.of(17, 30), 90, LUNES_Y_MIERCOLES, 30));
        when(courseDao.insert(curso)).thenReturn(7L);

        assertEquals(7L, service.createCourse(curso).id());
    }

    @Test
    void laOcupacionSeCompruebaEnElMomentoEnQueEmpiezaOtroCurso() {
        stubCompartidaConCursos(
                cursoConPlazas(1L, "Aquagym", LocalTime.of(16, 0), 90, LUNES_Y_MIERCOLES, 20),
                cursoConPlazas(2L, "Natacion avanzada", LocalTime.of(17, 30), 90, LUNES_Y_MIERCOLES, 31));

        ValidationException e = assertThrows(ValidationException.class, () -> service.createCourse(cursoNuevo()));

        assertEquals("course.facilityCapacityExceeded", e.getKey());
        assertEquals(LocalTime.of(17, 30), e.getArgs()[1]);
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

        assertEquals(7L, service.createCourse(curso).id());
    }

    // --- Plazas disponibles ---

    private static CourseSchedule horarioNuevo() {
        return new CourseSchedule(INICIO, FIN, LocalTime.of(17, 0), 60, LUNES_Y_MIERCOLES);
    }

    @Test
    void conLaInstalacionLibreSePuedeUsarTodoElAforo() throws ApplicationException {
        when(facilityDao.getById(INSTALACION_ID)).thenReturn(Optional.of(PISCINA_COMPARTIDA));
        when(courseDao.findByFacilityBetween(INSTALACION_ID, INICIO, FIN)).thenReturn(List.of());

        SeatAvailability disponibles = service.availableSeats(INSTALACION_ID, horarioNuevo());

        assertEquals(new SeatAvailability(40, 40, List.of()), disponibles);
    }

    @Test
    void lasPlazasDisponiblesDescuentanLasDelMayorSolapamiento() throws ApplicationException {
        when(facilityDao.getById(INSTALACION_ID)).thenReturn(Optional.of(PISCINA_COMPARTIDA));
        when(courseDao.findByFacilityBetween(INSTALACION_ID, INICIO, FIN)).thenReturn(List.of(
                cursoConPlazas(1L, "Aquagym", LocalTime.of(16, 0), 90, LUNES_Y_MIERCOLES, 20),
                cursoConPlazas(2L, "Natacion avanzada", LocalTime.of(17, 30), 90, LUNES_Y_MIERCOLES, 5),
                cursoConPlazas(3L, "Otro dia", LocalTime.of(17, 0), 60, EnumSet.of(DayOfWeek.TUESDAY), 30)));

        SeatAvailability disponibles = service.availableSeats(INSTALACION_ID, horarioNuevo());

        // Aquagym (20) acaba a las 17:30, justo cuando empieza Natacion avanzada (5): nunca coinciden los dos
        assertEquals(new SeatAvailability(40, 20, List.of("Aquagym", "Natacion avanzada")), disponibles);
    }

    @Test
    void siLaInstalacionNoAdmiteVariosCursosNoQuedanPlazasEnUnaFranjaOcupada() throws ApplicationException {
        when(facilityDao.getById(INSTALACION_ID)).thenReturn(Optional.of(PISCINA));
        when(courseDao.findByFacilityBetween(INSTALACION_ID, INICIO, FIN)).thenReturn(List.of(
                cursoConPlazas(1L, "Aquagym", LocalTime.of(17, 0), 60, LUNES_Y_MIERCOLES, 5)));

        assertEquals(new SeatAvailability(40, 0, List.of("Aquagym")), service.availableSeats(INSTALACION_ID, horarioNuevo()));
    }

    @Test
    void lasPlazasDisponiblesNuncaSonNegativas() throws ApplicationException {
        when(facilityDao.getById(INSTALACION_ID)).thenReturn(Optional.of(PISCINA_COMPARTIDA));
        when(courseDao.findByFacilityBetween(INSTALACION_ID, INICIO, FIN)).thenReturn(List.of(
                cursoConPlazas(1L, "Aquagym", LocalTime.of(17, 0), 60, LUNES_Y_MIERCOLES, 40),
                cursoConPlazas(2L, "Natacion avanzada", LocalTime.of(17, 0), 60, LUNES_Y_MIERCOLES, 10)));

        assertEquals(0, service.availableSeats(INSTALACION_ID, horarioNuevo()).available());
    }

    @Test
    void paraConsultarLasPlazasLaInstalacionDebeExistirYElHorarioTenerSentido() {
        when(facilityDao.getById(99L)).thenReturn(Optional.empty());
        assertError("course.facilityNotFound", () -> service.availableSeats(99L, horarioNuevo()));

        when(facilityDao.getById(INSTALACION_ID)).thenReturn(Optional.of(PISCINA));
        assertError("course.invalidDates", () -> service.availableSeats(INSTALACION_ID,
                new CourseSchedule(FIN, INICIO, LocalTime.of(17, 0), 60, LUNES_Y_MIERCOLES)));
        assertError("course.invalidDays", () -> service.availableSeats(INSTALACION_ID,
                new CourseSchedule(INICIO, FIN, LocalTime.of(17, 0), 60, Set.of())));
    }

    // --- Listados ---

    @Test
    void listCoursesCompletaCadaCursoConNombresYOcupacion() {
        Course yoga = curso(1L, "Yoga", LocalTime.of(10, 0), 60, LUNES_Y_MIERCOLES);
        Course sinEntrenador = new Course(2L, "Torneo", yoga.schedule(), 8, 2L, null);
        when(courseDao.findAll()).thenReturn(List.of(yoga, sinEntrenador));
        stubNombresYOcupacion(Map.of(1L, new EnrollmentCount(4, 2)));

        assertEquals(List.of(
                new CourseDto(1L, "Yoga", yoga.schedule(), 10, INSTALACION_ID, "Piscina", ENTRENADOR_ID, "Ana Perez", 4, 2),
                new CourseDto(2L, "Torneo", yoga.schedule(), 8, 2L, "Pistas", null, null, 0, 0)),
                service.listCourses());
    }

    @Test
    void listCoursesSinCursosNoConsultaNada() {
        when(courseDao.findAll()).thenReturn(List.of());

        assertEquals(List.of(), service.listCourses());
        verifyNoInteractions(facilityDao, userDao, subscriptionDao);
    }

    @Test
    void cadaDatoSePideUnaSolaVezParaTodosLosCursos() {
        when(courseDao.findAll()).thenReturn(List.of(
                curso(1L, "Yoga", LocalTime.of(10, 0), 60, LUNES_Y_MIERCOLES),
                curso(2L, "Pilates", LocalTime.of(12, 0), 60, LUNES_Y_MIERCOLES)));
        stubNombresYOcupacion(Map.of());

        service.listCourses();

        verify(facilityDao).getAll();
        verify(userDao).getByIds(Set.of(ENTRENADOR_ID));
        verify(subscriptionDao).countByCourses(List.of(1L, 2L));
    }

    @Test
    void listCoursesByFacilityDevuelveLosCursosDeLaInstalacion() {
        Course yoga = curso(1L, "Yoga", LocalTime.of(10, 0), 60, LUNES_Y_MIERCOLES);
        when(courseDao.findByFacility(INSTALACION_ID)).thenReturn(List.of(yoga));
        stubNombresYOcupacion(Map.of());

        assertEquals(List.of(CourseDto.of(yoga, "Piscina", "Ana Perez", EnrollmentCount.NONE)),
                service.listCoursesByFacility(INSTALACION_ID));
    }

    @Test
    void listAvailableForNoIncluyeLosCursosTerminados() {
        Course terminado = cursoConFechas(1L, HOY.minusMonths(3), HOY.minusDays(1));
        Course terminaHoy = cursoConFechas(2L, HOY.minusMonths(1), HOY);
        Course futuro = cursoConFechas(3L, HOY.plusDays(7), HOY.plusMonths(2));
        when(courseDao.findAll()).thenReturn(List.of(terminado, terminaHoy, futuro));
        when(subscriptionDao.findCurrentByClient(CLIENTE_ID)).thenReturn(List.of());
        stubNombresYOcupacion(Map.of());

        assertEquals(List.of(2L, 3L), service.listAvailableFor(CLIENTE_ID).stream().map(CourseDto::id).toList());
    }

    @Test
    void listAvailableForNoIncluyeLosCursosEnLosQueYaEstaInscritoOEnEspera() {
        Course activo = cursoConFechas(1L, HOY, HOY.plusMonths(1));
        Course enEspera = cursoConFechas(2L, HOY, HOY.plusMonths(1));
        Course libre = cursoConFechas(3L, HOY, HOY.plusMonths(1));
        when(courseDao.findAll()).thenReturn(List.of(activo, enEspera, libre));
        when(subscriptionDao.findCurrentByClient(CLIENTE_ID)).thenReturn(List.of(
                new CourseSubscriptionDto(10L, 1L, CLIENTE_ID, SubscriptionStatus.ACTIVE,
                        LocalDateTime.of(2026, 10, 1, 10, 0), null),
                new CourseSubscriptionDto(11L, 2L, CLIENTE_ID, SubscriptionStatus.WAITLIST,
                        LocalDateTime.of(2026, 10, 1, 11, 0), null)));
        stubNombresYOcupacion(Map.of(3L, new EnrollmentCount(1, 0)));

        assertEquals(List.of(CourseDto.of(libre, "Piscina", "Ana Perez", new EnrollmentCount(1, 0))),
                service.listAvailableFor(CLIENTE_ID));
    }

    @Test
    void listInstructorsDevuelveLosEntrenadoresActivos() {
        when(employeeDao.getActiveInstructors()).thenReturn(List.of(ENTRENADOR));

        assertEquals(List.of(ENTRENADOR), service.listInstructors());
    }

    // --- Inscribirse ---

    @Test
    void siQuedaPlazaLibreElClienteEntraConPlaza() throws ApplicationException {
        stubCursoBloqueado(cursoEnMarcha());
        stubOcupacion(1, 0);
        stubCliente();
        when(subscriptionDao.findCurrent(CURSO_ID, CLIENTE_ID)).thenReturn(Optional.empty());

        assertEquals(SubscriptionStatus.ACTIVE, service.enroll(CURSO_ID, CLIENTE_ID));
        verify(subscriptionDao).insert(CURSO_ID, CLIENTE_ID, SubscriptionStatus.ACTIVE);
    }

    @Test
    void siElCursoEstaLlenoElClienteEntraEnLaListaDeEspera() throws ApplicationException {
        stubCursoBloqueado(cursoEnMarcha());
        stubOcupacion(2, 0);
        stubCliente();
        when(subscriptionDao.findCurrent(CURSO_ID, CLIENTE_ID)).thenReturn(Optional.empty());

        assertEquals(SubscriptionStatus.WAITLIST, service.enroll(CURSO_ID, CLIENTE_ID));
        verify(subscriptionDao).insert(CURSO_ID, CLIENTE_ID, SubscriptionStatus.WAITLIST);
    }

    @Test
    void siHayAlguienEsperandoElClienteNoSeSaltaLaCola() throws ApplicationException {
        stubCursoBloqueado(cursoEnMarcha());
        stubOcupacion(1, 1);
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
        stubCursoBloqueado(cursoEnMarcha());
        when(clientDao.existsActive(CLIENTE_ID)).thenReturn(false);

        assertThrows(NotFoundException.class, () -> service.enroll(CURSO_ID, CLIENTE_ID));
        verify(subscriptionDao, never()).insert(anyLong(), anyLong(), any());
    }

    @Test
    void noSePuedeUnirseAUnCursoTerminado() {
        stubCursoBloqueado(new Course(CURSO_ID, "Natacion",
                new CourseSchedule(HOY.minusMonths(2), HOY.minusDays(1), LocalTime.of(17, 0), 60, LUNES_Y_MIERCOLES),
                2, INSTALACION_ID, ENTRENADOR_ID));
        stubCliente();

        assertError("course.ended", () -> service.enroll(CURSO_ID, CLIENTE_ID));
        verify(subscriptionDao, never()).insert(anyLong(), anyLong(), any());
    }

    @Test
    void noSePuedeInscribirDosVecesEnElMismoCurso() {
        stubCursoBloqueado(cursoEnMarcha());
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
        stubCursoBloqueado(cursoEnMarcha());
        when(subscriptionDao.findCurrent(CURSO_ID, CLIENTE_ID)).thenReturn(Optional.of(inscripcion(SubscriptionStatus.ACTIVE)));
        when(subscriptionDao.cancel(INSCRIPCION_ID)).thenReturn(true);
        when(subscriptionDao.findFirstWaiting(CURSO_ID)).thenReturn(Optional.of(siguiente));
        when(subscriptionDao.activate(101L)).thenReturn(true);

        service.unsubscribe(CURSO_ID, CLIENTE_ID);

        verify(subscriptionDao).cancel(INSCRIPCION_ID);
        verify(subscriptionDao).activate(101L);
        // La baja es del socio; el paso de la lista de espera a la plaza lo hace el sistema
        verify(auditLog).record(eq(AuditActor.user(CLIENTE_ID)), eq(AuditAction.COURSE_UNSUBSCRIBED), eq(CURSO_ID), any());
        verify(auditLog).record(AuditActor.SYSTEM, AuditAction.COURSE_WAITLIST_PROMOTED, CURSO_ID,
                AuditDetails.of("subscriptionId", 101L, "clientId", 11L));
    }

    @Test
    void sinListaDeEsperaLaPlazaQuedaLibre() throws ApplicationException {
        stubCursoBloqueado(cursoEnMarcha());
        when(subscriptionDao.findCurrent(CURSO_ID, CLIENTE_ID)).thenReturn(Optional.of(inscripcion(SubscriptionStatus.ACTIVE)));
        when(subscriptionDao.cancel(INSCRIPCION_ID)).thenReturn(true);
        when(subscriptionDao.findFirstWaiting(CURSO_ID)).thenReturn(Optional.empty());

        service.unsubscribe(CURSO_ID, CLIENTE_ID);

        verify(subscriptionDao, never()).activate(anyLong());
        verify(auditLog, never()).record(any(), eq(AuditAction.COURSE_WAITLIST_PROMOTED), any(), any());
    }

    @Test
    void salirDeLaListaDeEsperaNoLiberaPlaza() throws ApplicationException {
        stubCursoBloqueado(cursoEnMarcha());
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
        stubCursoBloqueado(cursoEnMarcha());
        when(subscriptionDao.findCurrent(CURSO_ID, CLIENTE_ID)).thenReturn(Optional.empty());

        assertError("course.notSubscribed", () -> service.unsubscribe(CURSO_ID, CLIENTE_ID));
        verify(subscriptionDao, never()).cancel(anyLong());
    }

    @Test
    void siLaBajaYaNoSePuedeAplicarEsUnErrorYNoSePromociona() {
        stubCursoBloqueado(cursoEnMarcha());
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
        Course cursoConPlaza = cursoConFechas(5L, INICIO, FIN);
        Course cursoEnEspera = cursoConFechas(6L, INICIO, FIN);
        when(subscriptionDao.findCurrentByClient(CLIENTE_ID)).thenReturn(List.of(conPlaza, enEspera));
        when(courseDao.findByIds(List.of(5L, 6L))).thenReturn(List.of(cursoConPlaza, cursoEnEspera));
        stubNombresYOcupacion(Map.of(5L, new EnrollmentCount(2, 0), 6L, new EnrollmentCount(2, 3)));
        when(subscriptionDao.waitlistPositions(CLIENTE_ID)).thenReturn(Map.of(6L, 3));

        List<ClientCourseDto> mios = service.listMine(CLIENTE_ID);

        assertEquals(List.of(
                new ClientCourseDto(CourseDto.of(cursoConPlaza, "Piscina", "Ana Perez", new EnrollmentCount(2, 0)),
                        SubscriptionStatus.ACTIVE, null),
                new ClientCourseDto(CourseDto.of(cursoEnEspera, "Piscina", "Ana Perez", new EnrollmentCount(2, 3)),
                        SubscriptionStatus.WAITLIST, 3)), mios);
        assertNull(mios.get(0).waitlistPosition());
    }

    @Test
    void listMineSinInscripcionesNoConsultaCursos() {
        when(subscriptionDao.findCurrentByClient(CLIENTE_ID)).thenReturn(List.of());
        when(courseDao.findByIds(List.of())).thenReturn(List.of());
        when(subscriptionDao.waitlistPositions(CLIENTE_ID)).thenReturn(Map.of());

        assertEquals(List.of(), service.listMine(CLIENTE_ID));
        verifyNoInteractions(facilityDao, userDao);
    }

    @Test
    void listMineConUnaInscripcionDeUnCursoQueNoExisteEsUnErrorInterno() {
        when(subscriptionDao.findCurrentByClient(CLIENTE_ID)).thenReturn(List.of(
                new CourseSubscriptionDto(1L, 5L, CLIENTE_ID, SubscriptionStatus.ACTIVE,
                        LocalDateTime.of(2026, 10, 1, 10, 0), null)));
        when(courseDao.findByIds(List.of(5L))).thenReturn(List.of());
        when(subscriptionDao.waitlistPositions(CLIENTE_ID)).thenReturn(Map.of());

        assertThrows(IllegalStateException.class, () -> service.listMine(CLIENTE_ID));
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
        when(employeeDao.getActiveInstructorById(ENTRENADOR_ID)).thenReturn(Optional.of(ENTRENADOR));
    }

    private void stubJornada(WorkdayDto... jornadas) {
        when(workdayDao.getActiveBetween(List.of(ENTRENADOR_ID), INICIO, FIN)).thenReturn(List.of(jornadas));
    }

    private void stubSinAusencias() {
        when(absenceRequestDao.findOverlapping(List.of(ENTRENADOR_ID), AbsenceStatus.APPROVED, INICIO, FIN))
                .thenReturn(List.of());
    }

    private void stubCompartidaConCursos(Course... enLaInstalacion) {
        when(facilityDao.getById(INSTALACION_ID)).thenReturn(Optional.of(PISCINA_COMPARTIDA));
        when(employeeDao.getActiveInstructorById(ENTRENADOR_ID)).thenReturn(Optional.of(ENTRENADOR));
        stubJornada(jornada(LocalTime.of(14, 0), INICIO.minusYears(1), FIN.plusYears(1)));
        stubSinAusencias();
        when(courseDao.findByInstructorBetween(ENTRENADOR_ID, INICIO, FIN)).thenReturn(List.of());
        when(courseDao.findByFacilityBetween(INSTALACION_ID, INICIO, FIN)).thenReturn(List.of(enLaInstalacion));
    }

    private void stubSinOtrosEventos() {
        when(courseDao.findByInstructorBetween(ENTRENADOR_ID, INICIO, FIN)).thenReturn(List.of());
        when(courseDao.findByFacilityBetween(INSTALACION_ID, INICIO, FIN)).thenReturn(List.of());
    }

    private void stubCursoBloqueado(Course curso) {
        when(courseDao.findByIdForUpdate(CURSO_ID)).thenReturn(Optional.of(curso));
    }

    /** Nombres de la instalacion 1 y del entrenador 2, y la ocupacion indicada por curso. */
    private void stubNombresYOcupacion(Map<Long, EnrollmentCount> ocupacion) {
        when(facilityDao.getAll()).thenReturn(List.of(PISCINA,
                new FacilityDto(2L, "Pistas", new FacilityTypeDto("OTHER", BookType.INDIVIDUAL), 8, null)));
        when(userDao.getByIds(any())).thenReturn(List.of(
                new UserDto(ENTRENADOR_ID, "Ana", "Perez", true)));
        when(subscriptionDao.countByCourses(any())).thenReturn(ocupacion);
    }

    private void stubOcupacion(int inscritos, int enEspera) {
        when(subscriptionDao.countByCourses(List.of(CURSO_ID)))
                .thenReturn(Map.of(CURSO_ID, new EnrollmentCount(inscritos, enEspera)));
    }

    private void stubCliente() {
        when(clientDao.existsActive(CLIENTE_ID)).thenReturn(true);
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

    private static Course curso(long id, String nombre, LocalTime hora, int duracion, Set<DayOfWeek> dias) {
        return new Course(id, nombre, new CourseSchedule(INICIO, FIN, hora, duracion, dias), 10,
                INSTALACION_ID, ENTRENADOR_ID);
    }

    private static Course cursoConPlazas(long id, String nombre, LocalTime hora, int duracion,
                                         Set<DayOfWeek> dias, int plazas) {
        return new Course(id, nombre, new CourseSchedule(INICIO, FIN, hora, duracion, dias), plazas,
                INSTALACION_ID, 99L);
    }

    private static Course cursoConFechas(long id, LocalDate inicio, LocalDate fin) {
        return new Course(id, "Curso " + id, new CourseSchedule(inicio, fin, LocalTime.of(17, 0), 60, LUNES_Y_MIERCOLES),
                10, INSTALACION_ID, ENTRENADOR_ID);
    }

    /** Curso de 2 plazas que ya ha empezado y no ha terminado. */
    private static Course cursoEnMarcha() {
        return new Course(CURSO_ID, "Natacion",
                new CourseSchedule(HOY.minusDays(7), HOY.plusMonths(1), LocalTime.of(17, 0), 60, LUNES_Y_MIERCOLES),
                2, INSTALACION_ID, ENTRENADOR_ID);
    }

    private static CourseSubscriptionDto inscripcion(SubscriptionStatus estado) {
        return new CourseSubscriptionDto(INSCRIPCION_ID, CURSO_ID, CLIENTE_ID, estado,
                LocalDateTime.of(2026, 10, 1, 10, 0), null);
    }
}
