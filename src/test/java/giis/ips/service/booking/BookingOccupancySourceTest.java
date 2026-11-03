package giis.ips.service.booking;

import giis.ips.domain.model.booking.ActiveBooking;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.facility.TypeUsage;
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
        messages.addMessage("booking.timeline.individual", Locale.getDefault(), "Reserva individual");
        messages.addMessage("booking.timeline.group", Locale.getDefault(), "Reserva en grupo");
        source = new BookingOccupancySource(bookingDao, facilityDao, messages);
    }

    @Test
    void cadaReservaIndividualEsUnaFranja() {
        when(facilityDao.getById(5)).thenReturn(Optional.of(new FacilityDto(5, "Gimnasio",
                new FacilityTypeDto("GYM", TypeUsage.INDIVIDUAL), 30, null)));
        when(bookingDao.findActiveByFacilityBetween(5, LUNES.atStartOfDay(), DOMINGO.plusDays(1).atStartOfDay()))
                .thenReturn(List.of(
                        new ActiveBooking(1, 20, "Alberto", 5, LUNES.atTime(10, 0)),
                        new ActiveBooking(3, 20, "Alberto", 5, LUNES.plusDays(2).atTime(18, 0))));

        assertEquals(List.of(
                new TimelineSlot(SlotKind.BOOKING, "Reserva individual", null, LUNES,
                        LocalTime.of(10, 0), LocalTime.of(11, 0), 1),
                new TimelineSlot(SlotKind.BOOKING, "Reserva individual", null, LUNES.plusDays(2),
                        LocalTime.of(18, 0), LocalTime.of(19, 0), 1)
        ), source.slots(5, LUNES, DOMINGO, false));
    }

    @Test
    void unaReservaEnGrupoEsUnaSolaFranja() {
        when(facilityDao.getById(6)).thenReturn(Optional.of(new FacilityDto(6, "Pádel",
                new FacilityTypeDto("PADEL", TypeUsage.COLLECTIVE), 4, null)));
        when(bookingDao.findActiveByFacilityBetween(6, LUNES.atStartOfDay(), DOMINGO.plusDays(1).atStartOfDay()))
                .thenReturn(List.of(
                        new ActiveBooking(1, 20, "Alberto", 6, LUNES.atTime(17, 0)),
                        new ActiveBooking(2, 21, "Beatriz", 6, LUNES.atTime(17, 0))));

        assertEquals(List.of(new TimelineSlot(SlotKind.BOOKING, "Reserva en grupo", null, LUNES,
                LocalTime.of(17, 0), LocalTime.of(18, 0), 2)), source.slots(6, LUNES, DOMINGO, false));
    }

    @Test
    void elAdministradorVeQuienHaReservado() {
        when(facilityDao.getById(6)).thenReturn(Optional.of(new FacilityDto(6, "Pádel",
                new FacilityTypeDto("PADEL", TypeUsage.COLLECTIVE), 4, null)));
        when(bookingDao.findActiveByFacilityBetween(6, LUNES.atStartOfDay(), DOMINGO.plusDays(1).atStartOfDay()))
                .thenReturn(List.of(
                        new ActiveBooking(1, 20, "Alberto Suárez", 6, LUNES.atTime(17, 0)),
                        new ActiveBooking(2, 21, "Beatriz León", 6, LUNES.atTime(17, 0))));

        assertEquals("Alberto Suárez, Beatriz León", source.slots(6, LUNES, DOMINGO, true).get(0).detail());
    }

    @Test
    void unaInstalacionQueNoExisteNoTieneFranjas() {
        when(facilityDao.getById(99)).thenReturn(Optional.empty());

        assertTrue(source.slots(99, LUNES, DOMINGO, true).isEmpty());
        verifyNoInteractions(bookingDao);
    }
}
