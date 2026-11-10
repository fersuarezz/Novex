/*
 * Filtros del dashboard: se aplican al cambiar cualquier desplegable (sin JavaScript queda el botón «Aplicar»)
 * y el de instalaciones solo ofrece las del tipo elegido.
 */
(function () {
    const form = document.querySelector('[data-dashboard-filter]');
    if (!form) return;

    const typeSelect = form.querySelector('[data-facility-type]');
    const facilitySelect = form.querySelector('[data-facility]');
    const activitySelect = form.querySelector('[data-activity]');

    function showFacilitiesOfType() {
        const type = typeSelect.value;
        for (const option of facilitySelect.options) {
            if (!option.dataset.type) continue; // «Todas»
            const hidden = type !== '' && option.dataset.type !== type;
            option.hidden = hidden;
            option.disabled = hidden;
        }
        if (facilitySelect.selectedOptions[0]?.disabled) {
            facilitySelect.value = '';
        }
    }

    // Al elegir instalación su tipo queda implícito: así el servidor no recibe una combinación imposible
    facilitySelect.addEventListener('change', () => {
        const option = facilitySelect.selectedOptions[0];
        if (option?.dataset.type) {
            typeSelect.value = option.dataset.type;
        }
        form.requestSubmit();
    });
    typeSelect.addEventListener('change', () => {
        showFacilitiesOfType();
        form.requestSubmit();
    });

    activitySelect.addEventListener('change', () => form.requestSubmit());

    showFacilitiesOfType();
})();
