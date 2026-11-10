// Inscribirse y darse de baja se piden a la API; al terminar se recarga la página para ver plazas y turnos reales
document.addEventListener('DOMContentLoaded', function () {
    const pagina = document.getElementById('course-texts');
    if (!pagina) {
        return;
    }
    const textos = pagina.dataset;

    async function enviar(boton, metodo, confirmacion) {
        if (confirmacion && !(await confirmar(confirmacion))) {
            return;
        }
        boton.disabled = true;
        try {
            const response = await fetch(boton.dataset.url, {
                method: metodo,
                headers: { 'Accept': 'application/json' }
            });
            const body = await response.json().catch(function () { return {}; });
            if (response.ok) {
                mostrarToastTrasRecarga('ok', body.mensaje);
                window.location.reload();
            } else {
                mostrarToast('error', body.detail || textos.errorMsg);
                boton.disabled = false;
            }
        } catch (e) {
            mostrarToast('error', textos.errorMsg);
            boton.disabled = false;
        }
    }

    document.addEventListener('click', function (event) {
        const inscribir = event.target.closest('[data-enroll]');
        if (inscribir) {
            enviar(inscribir, 'POST');
            return;
        }
        const baja = event.target.closest('[data-unsubscribe]');
        if (baja) {
            enviar(baja, 'DELETE', textos.unsubscribeConfirm);
        }
    });
});
