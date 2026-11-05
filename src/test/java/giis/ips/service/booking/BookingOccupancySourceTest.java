package giis.ips.service.booking;

import giis.ips.domain.model.booking.ActiveBooking;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.facility.BookType;
import giis.ips.domain.model.facility.timeline.SlotKind;
import giis.ips.domain.model.facility.timeline.TimelineSlot;
import giis.ips.service.facility.FacilityDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.support.StaticMessageSource;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingOccupancySourceTest {

    private static final LocalDate LUNES = LocalDate.of(2026, 11, 2);
    private static final LocalDate DOMINGO = LUNES.plusDays(6);

    @Mock
    private BookingDao bookingDao;

    @Mock
    private FacilityDao facilityDao;

    private BookingOccupancySource source;

    @BeforeEach
    void setUp() {
        StaticMessageSource messages = new StaticMessageSource();
        Locale locale = Locale.getDefault();
        messages.addMessage("booking.timeline.individual", locale, "{0,choice,1#1 reserva|1<{0} reservas}");
        messages.addMessage("booking.timeline.group", locale, "Grupo de {0}");
        messages.addMessage("booking.timeline.free", locale, "Quedan {0} plazas");
        messages.addMessage("booking.timeline.occupied", locale, "{0} de {1} plazas ocupadas");
        messages.addMessage("booking.timeline.groupSummary", locale, "{0} personas");
        messages.addMessage("booking.timeline.more", locale, "{0} y {1} más");
        source = new BookingOccupancySource(bookingDao, facilityDao, messages);
    }

    @Test
    void lasReservasIndividualesDeLaMismaHoraSonUnaFranjaConLasPlazasQueQuedan() {
        when(facilityDao.getById(5)).thenReturn(Optional.of(new FacilityDto(5, "Gimnasio",
                new FacilityTypeDto("GYM", BookType.INDIVIDUAL), 30, null)));
        when(bookingDao.findActiveByFacilityBetween(5, LUNES.atStartOfDay(), DOMINGO.plusDays(1).atStartOfDay()))
                .thenReturn(List.of(
                        new ActiveBooking(1, 20, "Alberto Suárez", 5, LUNES.atTime(10, 0)),
                        new ActiveBooking(2, 21, "Beatriz León", 5, LUNES.atTime(10, 0)),
                        new ActiveBooking(3, 20, "Alberto Suárez", 5, LUNES.plusDays(2).atTime(18, 0))));

        assertEquals(List.of(
                new TimelineSlot(SlotKind.BOOKING, "2 reservas", null, LUNES,
                        LocalTime.of(10, 0), LocalTime.of(11, 0), 2, "Quedan 28 plazas", "2 de 30 plazas ocupadas"),
                new TimelineSlot(SlotKind.BOOKING, "1 reserva", null, LUNES.plusDays(2),
                        LocalTime.of(18, 0), LocalTime.of(19, 0), 1, "Quedan 29 plazas", "1 de 30 plazas ocupadas")
        ), source.slots(5, LUNES, DOMINGO, false));
    }

    @Test
    void unaReservaEnGrupoEsUnaSolaFranjaConElTamanoDelGrupo() {
        when(facilityDao.getById(6)).thenReturn(Optional.of(new FacilityDto(6, "Pádel",
                new FacilityTypeDto("PADEL", BookType.COLLECTIVE), 4, null)));
        when(bookingDao.findActiveByFacilityBetween(6, LUNES.atStartOfDay(), DOMINGO.plusDays(1).atStartOfDay()))
                .thenReturn(List.of(
                        new ActiveBooking(1, 20, "Alberto", 6, LUNES.atTime(17, 0)),
                        new ActiveBooking(2, 21, "Beatriz", 6, LUNES.atTime(17, 0))));

        // El tamaño ya va en el título: el socio no ve más líneas
        assertEquals(List.of(new TimelineSlot(SlotKind.BOOKING, "Grupo de 2", null, LUNES,
                LocalTime.of(17, 0), LocalTime.of(18, 0), 2, "", "2 personas")), source.slots(6, LUNES, DOMINGO, false));
    }

    @Test
    void elAdministradorVeLosNombresDePilaYLosCompletosAlPasarElRaton() {
        when(facilityDao.getById(5)).thenReturn(Optional.of(new FacilityDto(5, "Gimnasio",
                new FacilityTypeDto("GYM", BookType.INDIVIDUAL), 30, null)));
        when(bookingDao.findActiveByFacilityBetween(5, LUNES.atStartOfDay(), DOMINGO.plusDays(1).atStartOfDay()))
                .thenReturn(List.of(
                        new ActiveBooking(1, 20, "Alberto Suárez", 5, LUNES.atTime(10, 0)),
                        new ActiveBooking(2, 21, "Beatriz León", 5, LUNES.atTime(10, 0)),
                        new ActiveBooking(3, 22, "Carla Soto", 5, LUNES.atTime(10, 0))));

        TimelineSlot franja = source.slots(5, LUNES, DOMINGO, true).get(0);

        assertEquals("Alberto, Beatriz y 1 más", franja.occupancy());
        assertEquals("3 de 30 plazas ocupadas: Alberto Suárez, Beatriz León, Carla Soto", franja.tooltip());
    }

    @Test
    void unaInstalacionQueNoExisteNoTieneFranjas() {
        when(facilityDao.getById(99)).thenReturn(Optional.empty());

        assertTrue(source.slots(99, LUNES, DOMINGO, true).isEmpty());
        verifyNoInteractions(bookingDao);
    }
}
