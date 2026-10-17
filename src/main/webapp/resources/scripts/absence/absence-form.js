document.addEventListener('DOMContentLoaded', function () {
    const start = document.getElementById('startDate');
    const end = document.getElementById('endDate');
    const summary = document.getElementById('absence-summary');
    const MS_PER_DAY = 24 * 60 * 60 * 1000;

    function actualizar() {
        // La fecha de fin no puede ser anterior a la de inicio
        end.min = start.value;
        if (start.value && (!end.value || end.value < start.value)) {
            end.value = start.value;
        }

        if (!start.value || !end.value) {
            summary.hidden = true;
            return;
        }
        const dias = Math.round((Date.parse(end.value) - Date.parse(start.value)) / MS_PER_DAY) + 1;
        const plantilla = dias === 1 ? summary.dataset.one : summary.dataset.many;
        summary.textContent = plantilla.replace('{0}', dias);
        summary.hidden = false;
    }

    start.addEventListener('change', actualizar);
    end.addEventListener('change', actualizar);
    actualizar();
});
