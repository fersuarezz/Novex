package giis.ips.service.workday;

import giis.ips.config.ClubHours;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.exception.WorkdayOverwriteException;
import giis.ips.domain.model.workday.WorkdayDto;
import giis.ips.domain.model.workday.WorkdayType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkdayServiceImplTest {

    private static final Set<DayOfWeek> LUNES_A_VIERNES = Set.of(
            DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY);

    private static final Set<DayOfWeek> MARTES_A_SABADO = Set.of(
            DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY);

    private static final LocalDate INICIO = LocalDate.of(2026, 1, 1);

    private static final LocalDate FIN = LocalDate.of(2026, 12, 31);

    @Mock
    private WorkdayDao workdayDao;

    private WorkdayServiceImpl service;

    @BeforeEach
    void setUp() {
        ClubHours club = new ClubHours(LocalTime.of(8, 0), LocalTime.of(22, 0));
        service = new WorkdayServiceImpl(workdayDao, new WorkdayValidator(club));
    }

    @Test
    void sinSolapesCreaLaJornadaParaElUsuario() throws ValidationException {
        when(workdayDao.getOverlapping(7L, INICIO, FIN)).thenReturn(List.of());

        service.save(7L, jornada(LUNES_A_VIERNES, LocalTime.of(8, 0)), false);

        verify(workdayDao).create(jornada(LUNES_A_VIERNES, LocalTime.of(8, 0)).withUserId(7L));
        verify(workdayDao, never()).update(any());
    }

    @Test
    void elUsuarioIndicadoPrevaleceSobreElDeLaJornada() throws ValidationException {
        when(workdayDao.getOverlapping(7L, INICIO, FIN)).thenReturn(List.of());

        service.save(7L, jornada(LUNES_A_VIERNES, LocalTime.of(8, 0)).withUserId(99L), false);

        verify(workdayDao).create(jornada(LUNES_A_VIERNES, LocalTime.of(8, 0)).withUserId(7L));
    }

    @Test
    void conUnaJornadaSolapadaLaModificaConservandoSuId() throws ValidationException {
        WorkdayDto existente = jornada(LUNES_A_VIERNES, LocalTime.of(8, 0)).withId(3L).withUserId(7L);
        when(workdayDao.getOverlapping(7L, INICIO, FIN)).thenReturn(List.of(existente));

        service.save(7L, jornada(MARTES_A_SABADO, LocalTime.of(9, 0)).withId(3L), false);

        verify(workdayDao).update(jornada(MARTES_A_SABADO, LocalTime.of(9, 0)).withId(3L).withUserId(7L));
        verify(workdayDao, never()).create(any());
    }

    @Test
    void siLaJornadaEsIdenticaALaExistenteNoEscribeNada() throws ValidationException {
        WorkdayDto existente = jornada(LUNES_A_VIERNES, LocalTime.of(8, 0)).withId(3L).withUserId(7L);
        when(workdayDao.getOverlapping(7L, INICIO, FIN)).thenReturn(List.of(existente));

        service.save(7L, jornada(LUNES_A_VIERNES, LocalTime.of(8, 0)), false);

        verify(workdayDao, never()).create(any());
        verify(workdayDao, never()).update(any());
    }

    @Test
    void alAnadirUnaJornadaQueSobrescribeOtraPideConfirmacionSinEscribir() {
        WorkdayDto existente = jornada(LUNES_A_VIERNES, LocalTime.of(8, 0)).withId(3L).withUserId(7L);
        when(workdayDao.getOverlapping(7L, INICIO, FIN)).thenReturn(List.of(existente));

        WorkdayOverwriteException error = assertThrows(WorkdayOverwriteException.class,
                () -> service.save(7L, jornada(MARTES_A_SABADO, LocalTime.of(9, 0)), false));

        assertEquals("workday.overwriteRequiresConfirmation", error.getKey());
        assertEquals(existente, error.getExisting());
        assertEquals(jornada(MARTES_A_SABADO, LocalTime.of(9, 0)).withUserId(7L), error.getProposed());
        verify(workdayDao, never()).create(any());
        verify(workdayDao, never()).update(any());
    }

    @Test
    void alAnadirUnaJornadaQueSobrescribeOtraConConfirmacionLaModifica() throws ValidationException {
        WorkdayDto existente = jornada(LUNES_A_VIERNES, LocalTime.of(8, 0)).withId(3L).withUserId(7L);
        when(workdayDao.getOverlapping(7L, INICIO, FIN)).thenReturn(List.of(existente));

        service.save(7L, jornada(MARTES_A_SABADO, LocalTime.of(9, 0)), true);

        verify(workdayDao).update(jornada(MARTES_A_SABADO, LocalTime.of(9, 0)).withId(3L).withUserId(7L));
    }

    @Test
    void editarUnaJornadaSobreSuPropioPeriodoNoPideConfirmacion() throws ValidationException {
        WorkdayDto existente = jornada(LUNES_A_VIERNES, LocalTime.of(8, 0)).withId(3L).withUserId(7L);
        when(workdayDao.getOverlapping(7L, INICIO, FIN)).thenReturn(List.of(existente));

        service.save(7L, jornada(MARTES_A_SABADO, LocalTime.of(9, 0)).withId(3L), false);

        verify(workdayDao).update(jornada(MARTES_A_SABADO, LocalTime.of(9, 0)).withId(3L).withUserId(7L));
    }

    @Test
    void editarUnaJornadaMoviendoSuPeriodoSobreOtraPideConfirmacion() {
        WorkdayDto otra = jornada(LUNES_A_VIERNES, LocalTime.of(8, 0)).withId(4L).withUserId(7L);
        when(workdayDao.getOverlapping(7L, INICIO, FIN)).thenReturn(List.of(otra));

        assertThrows(WorkdayOverwriteException.class,
                () -> service.save(7L, jornada(MARTES_A_SABADO, LocalTime.of(9, 0)).withId(3L), false));

        verify(workdayDao, never()).update(any());
    }

    @Test
    void anadirUnaJornadaIdenticaALaSolapadaNoPideConfirmacionNiEscribe() throws ValidationException {
        WorkdayDto existente = jornada(LUNES_A_VIERNES, LocalTime.of(8, 0)).withId(3L).withUserId(7L);
        when(workdayDao.getOverlapping(7L, INICIO, FIN)).thenReturn(List.of(existente));

        service.save(7L, jornada(LUNES_A_VIERNES, LocalTime.of(8, 0)), false);

        verify(workdayDao, never()).update(any());
    }

    @Test
    void conVariasJornadasSolapadasNoPideConfirmacionSinoQueEsInvalido() {
        WorkdayDto primera = jornada(LUNES_A_VIERNES, LocalTime.of(8, 0)).withId(3L).withUserId(7L);
        WorkdayDto segunda = jornada(LUNES_A_VIERNES, LocalTime.of(8, 0)).withId(4L).withUserId(7L);
        when(workdayDao.getOverlapping(7L, INICIO, FIN)).thenReturn(List.of(primera, segunda));

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.save(7L, jornada(LUNES_A_VIERNES, LocalTime.of(8, 0)), false));

        assertEquals("workday.overlappingWorkdays", error.getKey());
        verify(workdayDao, never()).create(any());
        verify(workdayDao, never()).update(any());
    }

    @Test
    void unaJornadaInvalidaSeRechazaSinConsultarNiEscribir() {
        ValidationException error = assertThrows(ValidationException.class,
                () -> service.save(7L, jornada(LUNES_A_VIERNES, LocalTime.of(7, 0)), false));

        assertEquals("workday.invalidStartTime", error.getKey());
        verifyNoInteractions(workdayDao);
    }

    @Test
    void sinJornadasSolapadasEsUnCambio() {
        when(workdayDao.getOverlapping(7L, INICIO, FIN)).thenReturn(List.of());

        assertTrue(service.isChange(7L, jornada(LUNES_A_VIERNES, LocalTime.of(8, 0))));
    }

    @Test
    void unaJornadaIdenticaALaExistenteNoEsUnCambio() {
        WorkdayDto existente = jornada(LUNES_A_VIERNES, LocalTime.of(8, 0)).withId(3L).withUserId(7L);
        when(workdayDao.getOverlapping(7L, INICIO, FIN)).thenReturn(List.of(existente));

        assertFalse(service.isChange(7L, jornada(LUNES_A_VIERNES, LocalTime.of(8, 0))));
    }

    @Test
    void unaJornadaDistintaDeLaExistenteEsUnCambio() {
        WorkdayDto existente = jornada(LUNES_A_VIERNES, LocalTime.of(8, 0)).withId(3L).withUserId(7L);
        when(workdayDao.getOverlapping(7L, INICIO, FIN)).thenReturn(List.of(existente));

        assertTrue(service.isChange(7L, jornada(MARTES_A_SABADO, LocalTime.of(8, 0))));
    }

    @Test
    void conVariasJornadasSolapadasEsUnCambio() {
        WorkdayDto primera = jornada(LUNES_A_VIERNES, LocalTime.of(8, 0)).withId(3L).withUserId(7L);
        WorkdayDto segunda = jornada(LUNES_A_VIERNES, LocalTime.of(8, 0)).withId(4L).withUserId(7L);
        when(workdayDao.getOverlapping(7L, INICIO, FIN)).thenReturn(List.of(primera, segunda));

        assertTrue(service.isChange(7L, jornada(LUNES_A_VIERNES, LocalTime.of(8, 0))));
    }

    @Test
    void consultarSiHayCambioNoEscribeNada() {
        when(workdayDao.getOverlapping(7L, INICIO, FIN)).thenReturn(List.of());

        service.isChange(7L, jornada(LUNES_A_VIERNES, LocalTime.of(8, 0)));

        verify(workdayDao, never()).create(any());
        verify(workdayDao, never()).update(any());
    }

    private WorkdayDto jornada(Set<DayOfWeek> dias, LocalTime entrada) {
        return new WorkdayDto(null, WorkdayType.FULL_TIME, INICIO, FIN, entrada, dias, null);
    }
}
