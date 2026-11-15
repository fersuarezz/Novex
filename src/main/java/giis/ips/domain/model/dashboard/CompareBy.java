package giis.ips.domain.model.dashboard;

/**
 * Por qué se parte el dashboard al comparar o explorar: cada opción elegida es un elemento. Los filtros de actividad,
 * tipo e instalación siguen valiendo como límite para todos los elementos (comparar los tipos de bono es partir por
 * tipo y limitar a bonos).
 */
public enum CompareBy {
    /** Una por instalación. */
    FACILITY,
    /** Una por tipo de instalación, que es también el tipo de bono y de cursillo. */
    TYPE,
    /** Bonos frente a cursillos. */
    ACTIVITY,
    /** Un rango de fechas por elemento: la misma instalación en enero de 2026 y en enero de 2027, por ejemplo. */
    PERIOD
}
