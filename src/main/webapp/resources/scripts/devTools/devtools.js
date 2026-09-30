document.addEventListener('DOMContentLoaded', function () {
    const contenedor = document.querySelector('.actions');
    const errorGenerico = contenedor.dataset.errorMsg;

    document.querySelectorAll('.api-form').forEach(function (form) {
        form.addEventListener('submit', async function (event) {
            event.preventDefault();
            const boton = form.querySelector('button');
            boton.disabled = true;
            try {
                const response = await fetch(form.action, {
                    method: 'POST',
                    headers: { 'Accept': 'application/json' }
                });
                const body = await response.json().catch(function () { return {}; });
                if (response.ok) {
                    mostrarToast('ok', body.mensaje);
                } else {
                    // ProblemDetail del RestExceptionHandler
                    mostrarToast('error', body.detail || errorGenerico);
                }
            } catch (e) {
                mostrarToast('error', errorGenerico);
            } finally {
                boton.disabled = false;
            }
        });
    });
});
