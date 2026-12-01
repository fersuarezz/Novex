/*
 * Controles del dashboard. Todo es un único formulario GET, así que cada cambio acaba en un envío y la URL
 * describe la vista (se puede compartir). Sin JavaScript queda el botón «Aplicar» con las fechas y los filtros.
 *
 *  - Periodo: semana, mes, año o «Personalizado», que despliega dos fechas; elegir uno borra lo del otro.
 *  - Vista: resumen (un filtro), comparar (el club partido por algo) o explorar (dos dimensiones cruzadas).
 *  - Resumen: cada desplegable aplica al cambiar y el de instalaciones solo ofrece las del tipo elegido.
 *  - Comparar y explorar: cada «eje» es una dimensión (instalaciones, tipos, actividad o periodos) con sus
 *    opciones. Se marcan las opciones y se aplica un instante después de la última, para poder marcar varias sin
 *    que la página se recargue en medio. Los periodos son filas de fechas que se envían como «desde_hasta».
 */
(function () {
    const form = document.querySelector('[data-dashboard-form]');
    if (!form) return;

    const q = (selector, root = form) => root.querySelector(selector);
    const qa = (selector, root = form) => [...root.querySelectorAll(selector)];
    const AUTO_APPLY_MS = 700;

    // --- Periodo y rango propio ---
    const periodInput = q('[data-period]');
    const modeInput = q('[data-mode]');
    const rangeFields = q('[data-range-fields]');
    const fromInput = q('[data-range-from]', rangeFields);
    const toInput = q('[data-range-to]', rangeFields);

    for (const button of qa('[data-period-preset]')) {
        button.addEventListener('click', () => {
            periodInput.value = button.dataset.periodPreset;
            periodInput.disabled = false;
            fromInput.value = '';
            toInput.value = '';
            form.requestSubmit();
        });
    }

    // «Personalizado» solo muestra las fechas: hasta que no hay dos válidas no cambia nada
    q('[data-period-custom]').addEventListener('click', () => {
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
    const typeSelect = q('[data-facility-type]');
    const facilitySelect = q('[data-facility]');
    const activitySelect = q('[data-activity]');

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

    // --- Comparar y explorar ---
    const axisElements = qa('[data-axis]');
    if (axisElements.length === 0) return;

    const today = new Date(form.dataset.today + 'T00:00:00');
    let timer;
    const scheduleApply = () => {
        clearTimeout(timer);
        timer = setTimeout(() => form.requestSubmit(), AUTO_APPLY_MS);
    };

    // Rangos que se pueden añadir con un clic: lo habitual al comparar épocas distintas
    const pad = n => String(n).padStart(2, '0');
    const iso = d => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
    const day = (y, m, d) => new Date(y, m, d);
    const monday = d => day(d.getFullYear(), d.getMonth(), d.getDate() - ((d.getDay() + 6) % 7));
    const PRESETS = {
        THIS_WEEK: () => [monday(today), today],
        LAST_WEEK: () => [day(today.getFullYear(), today.getMonth(), monday(today).getDate() - 7),
            day(today.getFullYear(), today.getMonth(), monday(today).getDate() - 1)],
        THIS_MONTH: () => [day(today.getFullYear(), today.getMonth(), 1), today],
        LAST_MONTH: () => [day(today.getFullYear(), today.getMonth() - 1, 1), day(today.getFullYear(), today.getMonth(), 0)],
        SAME_MONTH_LAST_YEAR: () => [day(today.getFullYear() - 1, today.getMonth(), 1),
            day(today.getFullYear() - 1, today.getMonth() + 1, 0)],
        THIS_YEAR: () => [day(today.getFullYear(), 0, 1), today],
        LAST_YEAR: () => [day(today.getFullYear() - 1, 0, 1), day(today.getFullYear() - 1, 11, 31)],
    };

    class Axis {
        constructor(element) {
            this.element = element;
            this.byInput = q('[data-by]', element);
            this.panel = q('[data-axis-panel]', element);
            this.pickName = element.dataset.pickName;
            this.max = Number(this.panel.dataset.max);
            this.min = Number(this.panel.dataset.min);
            this.hint = q('[data-hint]', element);
            this.rows = q('[data-period-rows]', element);
            this.template = q('[data-period-template]', element);
            this.presetSelect = q('[data-period-preset-select]', element);
            this.wire();
            this.refresh();
        }

        get dimension() {
            return this.byInput.value;
        }

        activeOptions() {
            return q(`[data-options="${this.dimension}"]`, this.element);
        }

        checkboxes() {
            const list = this.dimension && this.dimension !== 'PERIOD' ? this.activeOptions() : null;
            return list ? qa('input[type="checkbox"]', list) : [];
        }

        periodRows() {
            return qa('[data-period-row]', this.rows);
        }

        // Una fila de fechas vale si tiene las dos y no acaba antes de empezar
        validRows() {
            return this.periodRows().filter(row => {
                const from = q('[data-range-from]', row).value;
                const to = q('[data-range-to]', row).value;
                return from && to && from <= to;
            });
        }

        count() {
            return this.dimension === 'PERIOD' ? this.validRows().length
                : this.checkboxes().filter(box => box.checked).length;
        }

        // Con el máximo marcado no se admiten más; por debajo del mínimo se dice qué falta
        refresh() {
            const chosen = this.count();
            const boxes = this.checkboxes();
            for (const box of boxes) {
                box.disabled = !box.checked && (chosen >= this.max || box.closest('li').hidden);
            }
            const rows = this.periodRows();
            rows.forEach((row, i) => {
                row.style.setProperty('--tone', `var(--chart-series-${i % 6})`);
                q('.compare-option__swatch', row).style.setProperty('--tone', `var(--chart-series-${i % 6})`);
            });
            if (this.presetSelect) this.presetSelect.disabled = rows.length >= this.max;
            this.hint.textContent = !this.dimension ? ''
                : chosen >= this.max ? this.hint.dataset.fullText
                    : chosen < this.min ? this.hint.dataset.minText : '';
            for (const row of rows) {
                const from = q('[data-range-from]', row).value;
                const to = q('[data-range-to]', row).value;
                row.classList.toggle('period-row--invalid', Boolean(from && to && from > to));
            }
        }

        addPeriodRow(from = '', to = '') {
            if (this.periodRows().length >= this.max) return;
            const row = this.template.content.firstElementChild.cloneNode(true);
            q('[data-range-from]', row).value = from;
            q('[data-range-to]', row).value = to;
            this.rows.append(row);
            this.wireRow(row);
            this.refresh();
            return row;
        }

        wireRow(row) {
            for (const input of qa('input[type="date"]', row)) {
                input.addEventListener('change', () => {
                    this.refresh();
                    this.changed();
                });
            }
            q('[data-period-remove]', row).addEventListener('click', () => {
                row.remove();
                this.refresh();
                this.changed();
            });
        }

        // Cambia algo de lo elegido: se aplica un instante después, salvo que falten fechas por poner
        changed() {
            onAxisChanged();
            scheduleApply();
        }

        setDimension(dimension, apply = true) {
            this.byInput.value = dimension;
            for (const button of qa('[data-axis-by]', this.element)) {
                const active = button.dataset.axisBy === dimension;
                button.classList.toggle('tab-active', active);
                button.setAttribute('aria-pressed', String(active));
            }
            this.panel.hidden = !dimension;
            for (const list of qa('[data-options]', this.element)) {
                const active = list.dataset.options === dimension;
                list.hidden = !active;
                for (const box of qa('input', list)) {
                    // Empezar de cero; bonos y cursillos ya vienen marcados, porque son solo dos
                    box.checked = active && dimension === 'ACTIVITY';
                    box.disabled = !active;
                }
            }
            // Los periodos empiezan con el mes anterior y el en curso, del más antiguo al más reciente: lo más habitual al comparar épocas
            for (const row of this.periodRows()) row.remove();
            if (dimension === 'PERIOD') {
                for (const preset of ['LAST_MONTH', 'THIS_MONTH']) {
                    const [from, to] = PRESETS[preset]();
                    this.addPeriodRow(iso(from), iso(to));
                }
            }
            this.refresh();
            if (apply) {
                onAxisChanged();
                form.requestSubmit();
            }
        }

        wire() {
            for (const button of qa('[data-axis-by]', this.element)) {
                button.addEventListener('click', () => {
                    if (button.disabled || this.dimension === button.dataset.axisBy) return;
                    this.setDimension(button.dataset.axisBy);
                });
            }
            for (const box of qa('input[type="checkbox"]', this.element)) {
                box.addEventListener('change', () => {
                    this.refresh();
                    this.changed();
                });
            }
            for (const row of this.periodRows()) this.wireRow(row);
            // Un menú con los periodos habituales; «a medida» añade una fila vacía para poner las fechas
            if (this.presetSelect) {
                this.presetSelect.addEventListener('change', () => {
                    const preset = this.presetSelect.value;
                    this.presetSelect.value = '';
                    if (!preset) return;
                    if (preset === 'BLANK') {
                        this.addPeriodRow()?.querySelector('[data-range-from]').focus();
                        return;
                    }
                    const [from, to] = PRESETS[preset]();
                    this.addPeriodRow(iso(from), iso(to));
                    this.changed();
                });
            }
        }
    }

    const axes = axisElements.map(element => new Axis(element));
    const [primary, secondary] = axes;

    // Los periodos se envían como una opción «desde_hasta» por cada fila completa
    form.addEventListener('formdata', event => {
        for (const axis of axes) {
            if (axis.dimension !== 'PERIOD') continue;
            for (const row of axis.validRows()) {
                event.formData.append(axis.pickName, `${q('[data-range-from]', row).value}_${q('[data-range-to]', row).value}`);
            }
        }
    });

    const FACILITY_OR_TYPE = ['FACILITY', 'TYPE'];
    const crosses = (a, b) => !a || !b || (a !== b && !(FACILITY_OR_TYPE.includes(a) && FACILITY_OR_TYPE.includes(b)));

    // Lo que una dimensión decide ya no se puede limitar aparte, y dos dimensiones no se pueden pisar
    function onAxisChanged() {
        const used = axes.map(axis => axis.dimension).filter(Boolean);
        for (const axis of axes) {
            const other = axes.find(candidate => candidate !== axis);
            for (const button of qa('[data-axis-by]', axis.element)) {
                const dimension = button.dataset.axisBy;
                const conflict = dimension !== '' && other && !crosses(dimension, other.dimension);
                button.disabled = conflict;
                button.title = '';
            }
        }
        if (secondary && secondary.dimension && !crosses(primary.dimension, secondary.dimension)) {
            secondary.setDimension('', false);
        }

        const hide = {
            activity: used.includes('ACTIVITY'),
            type: used.includes('TYPE'),
            facility: used.includes('FACILITY') || used.includes('TYPE'),
        };
        for (const [scope, hidden] of Object.entries(hide)) {
            const field = q(`[data-scope="${scope}"]`);
            if (!field) continue;
            field.hidden = hidden;
            q('select', field).disabled = hidden;
        }
        const scopeRow = q('[data-scope-row]');
        if (scopeRow) scopeRow.hidden = Object.values(hide).every(Boolean);

        const global = q('[data-global-period]');
        if (global) global.hidden = used.includes('PERIOD');
        showFacilitiesInScope();
    }

    // Limitar a un tipo deja solo sus instalaciones, tanto en el desplegable como en las casillas
    const scopeType = q('[data-scope-type]');
    const scopeFacility = q('[data-scope-facility]');
    function showFacilitiesInScope() {
        if (scopeType && scopeFacility) showFacilitiesOfType(scopeType, scopeFacility);
        for (const axis of axes) {
            if (axis.dimension !== 'FACILITY') continue;
            for (const li of qa('li', axis.activeOptions())) {
                const hidden = scopeType && scopeType.value !== '' && q('[data-type]', li).dataset.type !== scopeType.value;
                li.hidden = hidden;
                if (hidden) q('input', li).checked = false;
            }
            axis.refresh();
        }
    }

    for (const select of qa('[data-scope-select]')) {
        select.addEventListener('change', () => {
            if (select === scopeFacility) {
                const type = select.selectedOptions[0]?.dataset.type;
                if (type && scopeType && scopeType.value !== type) scopeType.value = type;
            }
            showFacilitiesInScope();
            form.requestSubmit();
        });
    }

    onAxisChanged();
})();
