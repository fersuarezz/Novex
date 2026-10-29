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
            const body = await enviar(form, form.querySelector('button'));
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
