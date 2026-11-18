package giis.ips.domain.model.booking;

import giis.ips.domain.model.facility.FacilityDto;
import jakarta.annotation.Nullable;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Lo que necesita el formulario de reserva de un socio, ya resuelto: qué se puede reservar y, si ha elegido
 * instalación, sus horas libres.
 *
 * @param facilities         instalaciones que se pueden reservar
 * @param passes             usos que le quedan al socio, sumando sus bonos, por tipo de instalación
 * @param facilityTypeCounts cuántas de esas instalaciones hay de cada tipo, para filtrar la lista
 * @param days               días en los que se puede reservar: de hoy al último dentro de las 72 horas
 * @param facility           instalación elegida, o null si no ha elegido ninguna que se pueda reservar
 * @param date               día elegido; hoy si no ha elegido ninguno de los que se ofrecen
 * @param hours              duración elegida (1 o 2 horas)
 * @param slots              horas a las que empieza una franja libre de esa duración, marcando las que el socio no
 *                           puede reservar por el límite de horas cada 24 horas; vacío sin instalación
 * @param dayBookings        reservas activas del socio ese día, en cualquier instalación, de la más temprana a la
 *                           más tardía; vacío sin instalación
 * @param cancellations      cancelaciones recientes del socio y, si está penalizado, hasta cuándo no puede cancelar
 */
public record BookingFormData(
        List<FacilityDto> facilities,
        Map<String, Integer> passes,
        Map<String, Long> facilityTypeCounts,
        List<BookingDay> days,
        @Nullable FacilityDto facility,
        LocalDate date,
        int hours,
        List<AvailableSlotDto> slots,
        List<ClientBookingDto> dayBookings,
        CancellationStatus cancellations
) {
    public BookingFormData(List<FacilityDto> facilities, Map<String, Integer> passes,
                           Map<String, Long> facilityTypeCounts, List<BookingDay> days, @Nullable FacilityDto facility,
                           LocalDate date, int hours, List<AvailableSlotDto> slots,
                           List<ClientBookingDto> dayBookings) {
        this(facilities, passes, facilityTypeCounts, days, facility, date, hours, slots, dayBookings,
                CancellationStatus.NONE);
    }

    /**
     * Horas que se pueden reservar de un mismo tipo de instalación cada 24 horas.
     */
    public int maxHoursPerDay() {
        return BookingSlot.MAX_HOURS_PER_DAY;
    }
}
