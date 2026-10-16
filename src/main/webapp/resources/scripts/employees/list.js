document.addEventListener('DOMContentLoaded', function () {
    const tarjeta = document.querySelector('.table-card');
    if (!tarjeta) {
        return;
    }
    const textos = tarjeta.dataset;

    function quitarEmpleado(boton) {
        const fila = boton.closest('tr');
        const detalle = fila.nextElementSibling;
        fila.remove();
        if (detalle && detalle.classList.contains('detail-row')) {
            detalle.remove();
        }
        if (!tarjeta.querySelector('tbody tr')) {
            mostrarListaVacia();
        }
    }

    function mostrarListaVacia() {
        const vacio = document.createElement('p');
        vacio.className = 'empty-state';
        vacio.textContent = textos.emptyMsg;
        tarjeta.querySelector('table').replaceWith(vacio);
    }

    tarjeta.addEventListener('click', async function (event) {
        const boton = event.target.closest('[data-deactivate-url]');
        if (!boton || !(await confirmar(textos.confirmMsg))) {
            return;
        }
        boton.disabled = true;
        try {
            const response = await fetch(boton.dataset.deactivateUrl, {
                method: 'POST',
                headers: { 'Accept': 'application/json' }
            });
            const body = await response.json().catch(function () { return {}; });
            if (response.ok) {
                quitarEmpleado(boton);
                mostrarToast('ok', body.mensaje);
            } else {
                mostrarToast('error', body.detail || textos.errorMsg);
                boton.disabled = false;
            }
        } catch (e) {
            mostrarToast('error', textos.errorMsg);
            boton.disabled = false;
        }
    });
});
