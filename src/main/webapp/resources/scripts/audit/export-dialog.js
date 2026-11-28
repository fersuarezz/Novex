/*
 * Ventana de exportar: según el formato elegido, desactiva los datos que no admite (el CSV solo lleva el registro y el
 * PDF solo los resúmenes) sin perder lo que estaba marcado, y no deja descargar si no queda nada marcado. Al
 * descargar, la ventana se cierra: el fichero se descarga sin salir de la página.
 */
document.addEventListener('DOMContentLoaded', function () {
    const form = document.querySelector('[data-export-form]');
    if (!form) {
        return;
    }
    const dialog = form.closest('dialog');
    const formats = Array.from(form.querySelectorAll('[data-export-format]'));
    const sections = Array.from(form.querySelectorAll('[data-export-section]'));
    const error = form.querySelector('[data-export-error]');

    function selectedFormat() {
        const checked = formats.find(function (radio) { return radio.checked; });
        return checked ? checked.value : '';
    }

    function update() {
        const format = selectedFormat();
        sections.forEach(function (checkbox) {
            const label = checkbox.closest('[data-formats]');
            const supported = label.dataset.formats.trim().split(/\s+/).indexOf(format) >= 0;
            // Desactivado no se envía, pero sigue marcado al volver a un formato que lo admite
            checkbox.disabled = !supported;
            label.classList.toggle('is-unavailable', !supported);
            label.querySelector('.audit-export__section-unavailable').hidden = supported;
        });
        error.hidden = true;
    }

    formats.forEach(function (radio) { radio.addEventListener('change', update); });
    sections.forEach(function (checkbox) {
        checkbox.addEventListener('change', function () { error.hidden = true; });
    });

    form.addEventListener('submit', function (event) {
        const any = sections.some(function (checkbox) { return checkbox.checked && !checkbox.disabled; });
        if (!any) {
            event.preventDefault();
            error.hidden = false;
            return;
        }
        // Se cierra después de enviar: el envío ya ha salido y la página no cambia
        setTimeout(function () { dialog.close(); }, 0);
    });

    update();
});
