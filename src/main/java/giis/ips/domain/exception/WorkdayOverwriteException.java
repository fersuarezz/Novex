package giis.ips.domain.exception;

import giis.ips.domain.model.workday.WorkdayDto;

import java.io.Serial;

public class WorkdayOverwriteException extends ValidationException {
    @Serial
    private static final long serialVersionUID = 1L;

    private final transient WorkdayDto existing;
    private final transient WorkdayDto proposed;

    public WorkdayOverwriteException(WorkdayDto existing, WorkdayDto proposed) {
        super("workday.overwriteRequiresConfirmation");
        this.existing = existing;
        this.proposed = proposed;
    }

    public WorkdayDto getExisting() {
        return existing;
    }

    public WorkdayDto getProposed() {
        return proposed;
    }
}
