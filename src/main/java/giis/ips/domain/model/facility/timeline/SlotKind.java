package giis.ips.domain.model.facility.timeline;

/**
 * Qué ocupa la instalación en una franja del calendario. Para mostrar un tipo nuevo basta con añadir su valor
 * aquí, el mensaje {@code facility.timeline.kind.<VALOR>} y su color (regla {@code .slot-kind--<VALOR>}) en {@code components.css}.
 */
public enum SlotKind {
    COURSE, BOOKING
}
