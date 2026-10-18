package giis.ips.domain.model.workday;

import lombok.Getter;

@Getter
public enum WorkdayType {
    FULL_TIME(8),
    PART_TIME(4);

    private final int dailyHours;

    WorkdayType(int dailyHours) {
        this.dailyHours = dailyHours;
    }

}

