document.addEventListener('DOMContentLoaded', function () {
    const formulario = document.getElementById('employee-form');
    const modal = document.getElementById('employee-modal');
    if (!formulario || !modal) {
        return;
    }
    const error = modal.querySelector('[data-form-error]');
    const enviar = modal.querySelector('button[form="employee-form"]');

    function aJson(form) {
        const datos = new FormData(form);
        const json = Object.fromEntries(datos);
        json.activeDays = datos.getAll('activeDays');
        return json;
    }

    function mostrarError(mensaje) {
        error.textContent = mensaje;
        error.hidden = false;
    }

    formulario.addEventListener('submit', async function (event) {
        event.preventDefault();
        error.hidden = true;
        enviar.disabled = true;
        try {
            const response = await fetch(formulario.action, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json', 'Accept': 'application/json' },
                body: JSON.stringify(aJson(formulario))
            });
            const body = await response.json().catch(function () { return {}; });
            if (response.ok) {
                mostrarToastTrasRecarga('ok', body.mensaje);
                location.reload();
                return;
            }
            mostrarError(body.detail || error.dataset.defaultMsg);
        } catch (e) {
            mostrarError(error.dataset.defaultMsg);
        }
        enviar.disabled = false;
    });
});
