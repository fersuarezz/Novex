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

    async function restablecerContrasena(boton) {
        if (!(await confirmar(textos.passwordConfirmMsg))) {
            return;
        }
        boton.disabled = true;
        try {
            const response = await fetch(boton.dataset.passwordUrl, {
                method: 'POST',
                headers: { 'Accept': 'application/json' }
            });
            const body = await response.json().catch(function () { return {}; });
            if (response.ok) {
                mostrarContrasena(body.password);
                mostrarToast('ok', body.mensaje);
            } else {
                mostrarToast('error', body.detail || textos.errorMsg);
            }
        } catch (e) {
            mostrarToast('error', textos.errorMsg);
        }
        boton.disabled = false;
    }

    function mostrarContrasena(contrasena) {
        const modal = document.getElementById('password-modal');
        modal.querySelector('[data-password-value]').textContent = contrasena;
        const copiar = modal.querySelector('[data-password-copy]');
        copiar.dataset.label = copiar.dataset.label || copiar.textContent;
        copiar.textContent = copiar.dataset.label;
        modal.returnValue = '';
        modal.showModal();
        // Al cerrarla no se guarda en la página: solo se mostraba esa vez
        modal.addEventListener('close', function () {
            modal.querySelector('[data-password-value]').textContent = '';
        }, { once: true });
    }

    document.addEventListener('click', async function (event) {
        const copiar = event.target.closest('[data-password-copy]');
        if (!copiar) {
            return;
        }
        event.preventDefault();
        const valor = document.querySelector('#password-modal [data-password-value]').textContent;
        try {
            await navigator.clipboard.writeText(valor);
            copiar.textContent = textos.copiedMsg;
        } catch (e) {
            // Sin permiso para el portapapeles: se puede seleccionar el texto a mano
        }
    });

    tarjeta.addEventListener('click', async function (event) {
        const botonContrasena = event.target.closest('[data-password-url]');
        if (botonContrasena) {
            await restablecerContrasena(botonContrasena);
            return;
        }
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
