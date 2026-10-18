document.addEventListener('DOMContentLoaded', function () {
    const modal = document.getElementById('measurement-modal');
    const form = modal.querySelector('form');
    const textos = modal.dataset;
    const etiqueta = modal.querySelector('[data-facility-label]');
    const error = modal.querySelector('[data-modal-error]');
    const botonGuardar = form.querySelector('button[type="submit"]');
    let facilityId = null;

    function mostrarError(mensaje) {
        error.textContent = mensaje;
        error.hidden = false;
    }

    document.querySelectorAll('[data-measure]').forEach(function (boton) {
        boton.addEventListener('click', function () {
            facilityId = boton.dataset.facilityId;
            etiqueta.textContent = boton.dataset.facilityName;
            form.reset();
            error.hidden = true;
            modal.showModal();
        });
    });

    modal.querySelector('[data-modal-close]').addEventListener('click', function () {
        modal.close();
    });

    form.addEventListener('submit', async function (event) {
        event.preventDefault();
        const datos = Object.fromEntries(new FormData(form));
        botonGuardar.disabled = true;
        try {
            const response = await fetch(textos.url + '/' + facilityId + '/measurements', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json', 'Accept': 'application/json' },
                body: JSON.stringify(datos)
            });
            const body = await response.json().catch(function () { return {}; });
            if (response.ok) {
                modal.close();
                mostrarToast('ok', body.mensaje);
                if (body.ticket) {
                    mostrarToast('warning', body.ticket);
                }
            } else {
                // ProblemDetail del RestExceptionHandler
                mostrarError(body.detail || textos.errorMsg);
            }
        } catch (e) {
            mostrarError(textos.errorMsg);
        } finally {
            botonGuardar.disabled = false;
        }
    });
});
