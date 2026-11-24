document.addEventListener('DOMContentLoaded', function () {
    document.querySelectorAll('[data-required-text]').forEach(function (campo) {
        function validar() {
            campo.setCustomValidity(campo.value.trim() ? '' : campo.dataset.requiredText);
        }
        campo.addEventListener('input', validar);
        validar();
    });
});

async function consultarCancelaciones(formulario) {
    try {
        const respuesta = await fetch(formulario.dataset.previewUrl, {
            method: 'POST',
            headers: { 'Accept': 'application/json' },
            body: new URLSearchParams(new FormData(formulario))
        });
        if (!respuesta.ok) {
            return 0;
        }
        return (await respuesta.json()).cancelled;
    } catch (e) {
        return 0;
    }
}

document.addEventListener('submit', async function (event) {
    const cierre = event.target.closest('[data-repair-close-form]');
    if (cierre) {
        event.preventDefault();
        if (await confirmar(cierre.dataset.confirm)) {
            cierre.submit();
        }
        return;
    }

    const formulario = event.target.closest('[data-repair-form]');
    if (!formulario) {
        return;
    }
    event.preventDefault();
    const boton = formulario.querySelector('button[type="submit"]');
    boton.disabled = true;

    const cancelaciones = await consultarCancelaciones(formulario);
    if (cancelaciones > 0) {
        const plantilla = cancelaciones === 1 ? formulario.dataset.confirmOne : formulario.dataset.confirmMany;
        if (!(await confirmar(plantilla.replace('{0}', cancelaciones)))) {
            boton.disabled = false;
            return;
        }
    }
    formulario.submit();
});
