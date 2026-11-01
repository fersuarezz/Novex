// Cada fila se guarda sola al pulsar Enter o salir de ella si ha cambiado; Esc deshace lo escrito.
// El alta es un formulario normal; el borrado pide confirmación y se hace con DELETE sin recargar.
document.addEventListener('DOMContentLoaded', function () {
    const textos = document.getElementById('pass-type-texts').dataset;

    const USOS = /^[1-9][0-9]*$/;
    const PRECIO = /^[0-9]+(\.[0-9]{1,2})?$/;

    function restaurar(fila) {
        fila.querySelectorAll('input').forEach(function (campo) {
            campo.value = campo.dataset.saved;
        });
    }

    async function guardar(fila) {
        const usos = fila.querySelector('[name="uses"]');
        const base = fila.querySelector('[name="basePrice"]');
        if (usos.value.trim() === usos.dataset.saved && base.value.trim() === base.dataset.saved) {
            return;
        }
        if (!USOS.test(usos.value.trim())) {
            mostrarToast('error', textos.invalidUses);
            restaurar(fila);
            return;
        }
        if (!PRECIO.test(base.value.trim())) {
            mostrarToast('error', textos.invalidPrice);
            restaurar(fila);
            return;
        }

        const datos = { uses: Number(usos.value.trim()), basePrice: Number(base.value.trim()).toFixed(2) };
        try {
            const response = await fetch(fila.dataset.url, {
                method: 'PUT',
                headers: { 'Content-Type': 'application/json', 'Accept': 'application/json' },
                body: JSON.stringify(datos)
            });
            const body = await response.json().catch(function () { return {}; });
            if (response.ok) {
                usos.value = usos.dataset.saved = String(datos.uses);
                base.value = base.dataset.saved = datos.basePrice;
                mostrarToast('ok', body.mensaje);
                return;
            }
            mostrarToast('error', body.detail || textos.errorMsg);
        } catch (e) {
            mostrarToast('error', textos.errorMsg);
        }
        restaurar(fila);
    }

    document.querySelectorAll('[data-pass-type]').forEach(function (fila) {
        // Pasar de usos a precio (o al revés) del mismo bono no guarda; se guarda al salir de la fila
        fila.addEventListener('focusout', function (event) {
            if (!event.relatedTarget || !fila.contains(event.relatedTarget) || !event.relatedTarget.matches('input')) {
                guardar(fila);
            }
        });
        fila.addEventListener('keydown', function (event) {
            if (!event.target.matches('input')) {
                return;
            }
            if (event.key === 'Enter') {
                event.preventDefault();
                event.target.blur();
            } else if (event.key === 'Escape') {
                event.target.value = event.target.dataset.saved;
                event.target.blur();
            }
        });
    });

    // La coma decimal se cambia por punto según se escribe, sin mover el cursor
    document.querySelectorAll('input[name="basePrice"]').forEach(function (campo) {
        campo.addEventListener('input', function () {
            if (campo.value.includes(',')) {
                const cursor = campo.selectionStart;
                campo.value = campo.value.replaceAll(',', '.');
                campo.setSelectionRange(cursor, cursor);
            }
        });
    });

    function quitarFila(fila) {
        const cuerpo = fila.closest('tbody');
        fila.remove();
        if (!cuerpo.querySelector('[data-pass-type]')) {
            const vacia = cuerpo.insertRow();
            const celda = vacia.insertCell();
            celda.colSpan = 3;
            celda.className = 'muted';
            celda.textContent = textos.emptyMsg;
        }
    }

    async function eliminar(boton) {
        if (!(await confirmar(textos.deleteConfirm))) {
            return;
        }
        const fila = boton.closest('[data-pass-type]');
        boton.disabled = true;
        try {
            const response = await fetch(fila.dataset.url, {
                method: 'DELETE',
                headers: { 'Accept': 'application/json' }
            });
            const body = await response.json().catch(function () { return {}; });
            if (response.ok) {
                quitarFila(fila);
                mostrarToast('ok', body.mensaje);
                return;
            }
            mostrarToast('error', body.detail || textos.errorMsg);
        } catch (e) {
            mostrarToast('error', textos.errorMsg);
        }
        boton.disabled = false;
    }

    document.querySelectorAll('[data-pass-type-delete]').forEach(function (boton) {
        boton.addEventListener('click', function () {
            eliminar(boton);
        });
    });
});
