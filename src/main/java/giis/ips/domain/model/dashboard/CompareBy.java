package giis.ips.domain.model.dashboard;

/**
 * Por qué se parte el dashboard al comparar: cada opción elegida es un elemento comparado. Los filtros de actividad
 * y tipo siguen valiendo como límite para todos los elementos (comparar los tipos de bono es partir por tipo y
 * limitar a bonos).
 */
public enum CompareBy {
    /** Una columna por instalación. */
    FACILITY,
    /** Una columna por tipo de instalación, que es también el tipo de bono y de cursillo. */
    TYPE,
    /** Bonos frente a cursillos. */
    ACTIVITY
}
