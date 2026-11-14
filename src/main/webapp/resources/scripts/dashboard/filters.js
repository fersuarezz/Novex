/*
 * Controles del dashboard. Todo es un único formulario GET, así que cada cambio acaba en un envío y la URL
 * describe la vista (se puede compartir). Sin JavaScript queda el botón «Aplicar» con las fechas y los filtros.
 *
 *  - Periodo: semana, mes, año o «Personalizado», que despliega dos fechas; elegir uno borra lo del otro.
 *  - Vista: resumen (un filtro) o comparar (el club partido por instalaciones, tipos o actividad).
 *  - Resumen: cada desplegable aplica al cambiar y el de instalaciones solo ofrece las del tipo elegido.
 *  - Comparar: se marcan las opciones a poner frente a frente; se aplica un instante después de la última marca,
 *    para poder marcar varias sin que la página se recargue en medio.
 */
(function () {
    const form = document.querySelector('[data-dashboard-form]');
    if (!form) return;

    // --- Periodo y rango propio ---
    const periodInput = form.querySelector('[data-period]');
    const modeInput = form.querySelector('[data-mode]');
    const rangeFields = form.querySelector('[data-range-fields]');
    const fromInput = form.querySelector('[data-range-from]');
    const toInput = form.querySelector('[data-range-to]');

    for (const button of form.querySelectorAll('[data-period-preset]')) {
        button.addEventListener('click', () => {
            periodInput.value = button.dataset.periodPreset;
            periodInput.disabled = false;
            fromInput.value = '';
            toInput.value = '';
            form.requestSubmit();
        });
    }

    // «Personalizado» solo muestra las fechas: hasta que no hay dos válidas no cambia nada
    form.querySelector('[data-period-custom]').addEventListener('click', () => {
        rangeFields.hidden = false;
        (fromInput.value ? toInput : fromInput).focus();
    });

    function applyCustomRange() {
        if (!fromInput.value || !toInput.value) return;
        periodInput.disabled = true;
        form.requestSubmit();
    }
    fromInput.addEventListener('change', applyCustomRange);
    toInput.addEventListener('change', applyCustomRange);

    // --- Vista (está en la cabecera, fuera del formulario) ---
    for (const button of document.querySelectorAll('[data-mode-switch]')) {
        button.addEventListener('click', () => {
            if (modeInput.value === button.dataset.modeSwitch) return;
            modeInput.value = button.dataset.modeSwitch;
            form.requestSubmit();
        });
    }

    // Las instalaciones de un desplegable se limitan al tipo que haya en el de al lado
    function showFacilitiesOfType(types, facilities) {
        for (const option of facilities.options) {
            if (!option.dataset.type) continue; // «Todas»
            const hidden = types.value !== '' && option.dataset.type !== types.value;
            option.hidden = hidden;
            option.disabled = hidden;
        }
        if (facilities.selectedOptions[0]?.disabled) {
            facilities.value = '';
        }
    }

    // --- Resumen ---
    const typeSelect = form.querySelector('[data-facility-type]');
    const facilitySelect = form.querySelector('[data-facility]');
    const activitySelect = form.querySelector('[data-activity]');

    if (facilitySelect && typeSelect && activitySelect) {
        // Al elegir instalación su tipo queda implícito: así el servidor no recibe una combinación imposible
        facilitySelect.addEventListener('change', () => {
            const option = facilitySelect.selectedOptions[0];
            if (option?.dataset.type) typeSelect.value = option.dataset.type;
            form.requestSubmit();
        });
        typeSelect.addEventListener('change', () => {
            showFacilitiesOfType(typeSelect, facilitySelect);
            form.requestSubmit();
        });
        activitySelect.addEventListener('change', () => form.requestSubmit());
        showFacilitiesOfType(typeSelect, facilitySelect);
    }

    // --- Comparar ---
    const panel = form.querySelector('[data-compare-panel]');
    if (!panel) return;

    const byInput = form.querySelector('[data-by]');
    const max = Number(panel.dataset.max);
    const min = Number(panel.dataset.min);
    const hint = panel.querySelector('[data-hint]');
    const activeOptions = () => panel.querySelector('[data-options]:not([hidden])');
    const checkboxes = () => [...activeOptions().querySelectorAll('input[type="checkbox"]')];
    const scopeType = form.querySelector('[data-scope-type]');
    const AUTO_APPLY_MS = 700;
    let timer;

    // Con el máximo marcado no se admiten más; con menos de dos se dice qué falta
    function refreshHint() {
        const boxes = checkboxes();
        const checked = boxes.filter(box => box.checked).length;
        for (const box of boxes) {
            box.disabled = !box.checked && (checked >= max || box.closest('li').hidden);
        }
        hint.textContent = checked >= max ? hint.dataset.fullText : checked < min ? hint.dataset.minText : '';
    }

    // Partir por instalación y limitar a un tipo deja solo las instalaciones de ese tipo
    function showFacilitiesInScope() {
        if (byInput.value !== 'FACILITY') return;
        for (const li of activeOptions().querySelectorAll('li')) {
            const hidden = scopeType.value !== '' && li.querySelector('[data-type]').dataset.type !== scopeType.value;
            li.hidden = hidden;
            const box = li.querySelector('input');
            if (hidden) box.checked = false;
        }
    }

    for (const box of panel.querySelectorAll('input[type="checkbox"]')) {
        box.addEventListener('change', () => {
            refreshHint();
            clearTimeout(timer);
            timer = setTimeout(() => form.requestSubmit(), AUTO_APPLY_MS);
        });
    }

    // Cambiar por qué se parte empieza de cero; bonos y cursillos ya vienen marcados, porque son solo dos
    for (const button of form.querySelectorAll('[data-compare-by]')) {
        button.addEventListener('click', () => {
            if (byInput.value === button.dataset.compareBy) return;
            byInput.value = button.dataset.compareBy;
            for (const list of panel.querySelectorAll('[data-options]')) {
                const active = list.dataset.options === byInput.value;
                list.hidden = !active;
                for (const box of list.querySelectorAll('input')) {
                    box.checked = active && byInput.value === 'ACTIVITY';
                    box.disabled = !active;
                }
            }
            // Partir por tipo no se limita por tipo, y partir por actividad no se limita por actividad
            for (const [scope, dimension] of [['activity', 'ACTIVITY'], ['type', 'TYPE']]) {
                const field = form.querySelector(`[data-scope="${scope}"]`);
                field.hidden = byInput.value === dimension;
                field.querySelector('select').disabled = field.hidden;
            }
            form.requestSubmit();
        });
    }

    for (const select of form.querySelectorAll('[data-scope-select]')) {
        select.addEventListener('change', () => {
            showFacilitiesInScope();
            form.requestSubmit();
        });
    }

    showFacilitiesInScope();
    refreshHint();
})();
