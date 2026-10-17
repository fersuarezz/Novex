package giis.ips.domain.model.absence;

public record AbsenceBalanceDto(AbsenceType type, int used) {

    public int total() {
        return type.getMaxDays();
    }

    public int remaining() {
        return total() - used;
    }
}