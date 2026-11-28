package giis.ips.domain.model.rental;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RentalDtoTest {

    private static final LocalDate DIA = LocalDate.of(2026, 12, 1);

    @Test
    void laFianzaSeRevisaCuandoHaPasadoElDia() {
        RentalDto alquiler = alquiler(null, RentalStatus.ACTIVE);

        assertEquals(DepositStatus.WAITING, alquiler.depositStatus(DIA.minusDays(1)));
        assertEquals(DepositStatus.WAITING, alquiler.depositStatus(DIA));
        assertEquals(DepositStatus.PENDING, alquiler.depositStatus(DIA.plusDays(1)));
        assertFalse(alquiler.canResolveDeposit(DIA));
        assertTrue(alquiler.canResolveDeposit(DIA.plusDays(1)));
        assertNull(alquiler.depositReturned());
    }

    @Test
    void sinDescuentoLaFianzaSeDevuelveEntera() {
        RentalDto alquiler = alquiler(new BigDecimal("0.00"), RentalStatus.ACTIVE);

        assertEquals(DepositStatus.RESOLVED, alquiler.depositStatus(DIA.plusDays(1)));
        assertEquals(new BigDecimal("500.00"), alquiler.depositReturned());
        assertFalse(alquiler.canResolveDeposit(DIA.plusDays(1)));
    }

    @Test
    void conDescuentoSeDevuelveElResto() {
        RentalDto alquiler = alquiler(new BigDecimal("150.00"), RentalStatus.ACTIVE);

        assertEquals(DepositStatus.RESOLVED, alquiler.depositStatus(DIA.plusDays(1)));
        assertEquals(new BigDecimal("350.00"), alquiler.depositReturned());
        assertFalse(alquiler.canResolveDeposit(DIA.plusDays(1)));
    }

    @Test
    void unAlquilerCanceladoNoTieneFianzaQueRevisar() {
        RentalDto alquiler = alquiler(null, RentalStatus.CANCELLED);

        assertEquals(DepositStatus.NONE, alquiler.depositStatus(DIA.plusDays(1)));
        assertFalse(alquiler.canResolveDeposit(DIA.plusDays(1)));
    }

    @Test
    void unAlquilerActivoSeDaPorFinalizadoCuandoPasaSuDia() {
        RentalDto alquiler = alquiler(null, RentalStatus.ACTIVE);

        assertEquals(RentalState.ACTIVE, alquiler.state(DIA.minusDays(1)));
        assertEquals(RentalState.ACTIVE, alquiler.state(DIA));
        assertEquals(RentalState.FINISHED, alquiler.state(DIA.plusDays(1)));
    }

    @Test
    void unAlquilerCanceladoSigueCanceladoAunquePaseSuDia() {
        RentalDto alquiler = alquiler(null, RentalStatus.CANCELLED);

        assertEquals(RentalState.CANCELLED, alquiler.state(DIA.minusDays(1)));
        assertEquals(RentalState.CANCELLED, alquiler.state(DIA.plusDays(1)));
    }

    @Test
    void elTotalPagadoEsAlquilerReservasCanceladasYFianza() {
        assertEquals(new BigDecimal("986.00"), alquiler(null, RentalStatus.ACTIVE).total());
    }

    private static RentalDto alquiler(BigDecimal deduction, RentalStatus status) {
        return new RentalDto(1L, DIA, 6L, "Pistas de Pádel", "Norte", "info@norte.es", "B12345678",
                new BigDecimal("480.00"), new BigDecimal("6.00"), new BigDecimal("500.00"), deduction,
                deduction == null ? null : DIA.plusDays(1).atTime(9, 0), status,
                status == RentalStatus.CANCELLED ? DIA.minusDays(1).atTime(9, 0) : null,
                status == RentalStatus.CANCELLED ? 12L : null, LocalDateTime.of(2026, 11, 23, 10, 0));
    }
}
