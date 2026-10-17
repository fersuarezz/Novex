package giis.ips.domain.model.absence;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AbsenceBalanceDtoTest {

    @Test
    void elTotalEsElMaximoDelTipo() {
        assertEquals(22, new AbsenceBalanceDto(AbsenceType.VACATION, 0).total());
        assertEquals(11, new AbsenceBalanceDto(AbsenceType.PERSONAL, 0).total());
    }

    @Test
    void losDiasRestantesSonElTotalMenosLosUsados() {
        assertEquals(17, new AbsenceBalanceDto(AbsenceType.VACATION, 5).remaining());
        assertEquals(0, new AbsenceBalanceDto(AbsenceType.PERSONAL, 11).remaining());
    }
}
