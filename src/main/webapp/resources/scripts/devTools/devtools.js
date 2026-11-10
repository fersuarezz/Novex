document.addEventListener('DOMContentLoaded', function () {
    const contenedor = document.querySelector('[data-error-msg]');
    const errorGenerico = contenedor.dataset.errorMsg;

    // Envia la peticion; avisa si falla y devuelve el cuerpo de la respuesta si la API la acepto, o null
    async function enviar(form, boton, opciones) {
        boton.disabled = true;
        try {
            const response = await fetch(form.action, Object.assign({
                method: 'POST',
                headers: { 'Accept': 'application/json' }
            }, opciones));
            const body = await response.json().catch(function () { return {}; });
            if (response.ok) {
                return body;
            }
            // ProblemDetail del RestExceptionHandler
            mostrarToast('error', body.detail || errorGenerico);
        } catch (e) {
            mostrarToast('error', errorGenerico);
        } finally {
            boton.disabled = false;
        }
        return null;
    }

    document.querySelectorAll('.api-form').forEach(function (form) {
        form.addEventListener('submit', async function (event) {
            event.preventDefault();
            // Los campos que tenga (p. ej. qué datos cargar) viajan como un formulario normal
            const body = await enviar(form, form.querySelector('button'), {
                body: new URLSearchParams(new FormData(form))
            });
            if (body) {
                mostrarToast('ok', body.mensaje);
            }
        });
    });

    // Formularios cuyos campos viajan como JSON: casillas a booleano y numeros a numero
    function datosDe(form) {
        const datos = {};
        form.querySelectorAll('[name]').forEach(function (campo) {
            if (campo.type === 'checkbox') {
                datos[campo.name] = campo.checked;
            } else if (campo.type === 'number') {
                datos[campo.name] = campo.value === '' ? null : Number(campo.value);
            } else {
                datos[campo.name] = campo.value;
            }
        });
        return datos;
    }

    // El aforo mínimo solo se muestra si el tipo elegido es de uso colectivo; si se oculta, se vacía para no enviarlo
    document.querySelectorAll('[data-book-type-select]').forEach(function (select) {
        const form = select.form;
        function actualizar() {
            const opcion = select.selectedOptions[0];
            const colectiva = !!opcion && opcion.dataset.bookType === 'COLLECTIVE';
            form.querySelectorAll('[data-collective-only]').forEach(function (el) {
                el.hidden = !colectiva;
                if (!colectiva) {
                    el.querySelectorAll('input').forEach(function (input) { input.value = ''; });
                }
            });
        }
        select.addEventListener('change', actualizar);
        // form.reset() cambia el desplegable sin lanzar 'change'
        form.addEventListener('reset', function () { setTimeout(actualizar, 0); });
        actualizar();
    });

    document.querySelectorAll('.json-form').forEach(function (form) {
        form.addEventListener('submit', async function (event) {
            event.preventDefault();
            const body = await enviar(form, form.querySelector('button[type=submit]'), {
                headers: { 'Accept': 'application/json', 'Content-Type': 'application/json' },
                body: JSON.stringify(datosDe(form))
            });
            if (!body) {
                return;
            }
            if (form.hasAttribute('data-reload')) {
                // Los desplegables de tipos se rellenan en el servidor
                mostrarToastTrasRecarga('ok', body.mensaje);
                window.location.reload();
            } else {
                mostrarToast('ok', body.mensaje);
                form.reset();
            }
        });
    });
});
