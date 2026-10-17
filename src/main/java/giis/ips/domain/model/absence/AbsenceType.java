package giis.ips.domain.model.absence;

import lombok.Getter;

@Getter
public enum AbsenceType {
    VACATION(22),
    PERSONAL(11);

    private final int maxDays;

    AbsenceType(int maxDays){
        this.maxDays = maxDays;
    }
}
