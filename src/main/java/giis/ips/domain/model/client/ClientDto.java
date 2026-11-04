package giis.ips.domain.model.client;

import java.time.LocalDate;
import java.time.Period;

public record ClientDto(
        long id,
        String name,
        String surname,
        boolean active,
        LocalDate birthDate,
        String iban,
        Long familyId
) {
    public int age(){
        return Period.between(birthDate, LocalDate.now()).getYears();
    }
}
