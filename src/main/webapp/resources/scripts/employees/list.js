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

    function quitarJornada(boton) {
        const tabla = boton.closest('table');
        const cuerpo = tabla.querySelector('tbody');
        boton.closest('tr').remove();
        if (!cuerpo.querySelector('tr')) {
            const vacio = document.createElement('span');
            vacio.className = 'muted';
            vacio.textContent = textos.workdayEmptyMsg;
            tabla.replaceWith(vacio);
        }
    }

    async function eliminarJornada(boton) {
        if (!(await confirmar(textos.workdayConfirmMsg))) {
            return;
        }
        boton.disabled = true;
        try {
            const response = await fetch(boton.dataset.workdayDeleteUrl, {
                method: 'DELETE',
                headers: { 'Accept': 'application/json' }
            });
            const body = await response.json().catch(function () { return {}; });
            if (response.ok) {
                quitarJornada(boton);
                mostrarToast('ok', body.mensaje);
            } else {
                mostrarToast('error', body.detail || textos.errorMsg);
                boton.disabled = false;
            }
        } catch (e) {
            mostrarToast('error', textos.errorMsg);
            boton.disabled = false;
        }
    }

    tarjeta.addEventListener('click', async function (event) {
        const botonJornada = event.target.closest('[data-workday-delete-url]');
        if (botonJornada) {
            await eliminarJornada(botonJornada);
            return;
        }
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
