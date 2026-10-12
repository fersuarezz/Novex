package giis.ips.controller.availability;

public enum AvailabilityView {
    FACILITIES, TEAMS;

    public String path() {
        return name().toLowerCase();
    }
}

