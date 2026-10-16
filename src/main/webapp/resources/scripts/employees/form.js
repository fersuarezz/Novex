document.addEventListener('DOMContentLoaded', function () {
    const formulario = document.getElementById('employee-form');
    const modal = document.getElementById('employee-modal');
    if (!formulario || !modal) {
        return;
    }
    const error = modal.querySelector('[data-form-error]');
    const textos = modal.querySelector('[data-form-texts]').dataset;
    const titulo = modal.querySelector('.modal__title');
    const enviar = modal.querySelector('button[form="employee-form"]');
    const urlAlta = formulario.action;
    let urlEdicion = null;

    function aJson(form) {
        const datos = new FormData(form);
        const json = Object.fromEntries(datos);
        json.activeDays = datos.getAll('activeDays');
        return json;
    }

    function mostrarError(mensaje) {
        error.textContent = mensaje;
        error.hidden = false;
    }

    function prepararModal() {
        const editando = urlEdicion !== null;
        titulo.textContent = editando ? textos.editTitle : textos.createTitle;
        enviar.textContent = editando ? textos.editSubmit : textos.createSubmit;
        error.hidden = true;
        enviar.disabled = false;
    }

    function prepararAlta() {
        formulario.reset();
        urlEdicion = null;
        prepararModal();
    }

    function rellenar(empleado) {
        ['nif', 'name', 'surname', 'email'].forEach(function (campo) {
            formulario.elements[campo].value = empleado[campo];
        });
        const jornada = empleado.workday;
        if (!jornada) {
            return;
        }
        formulario.elements['startTime'].value = jornada.startHour.slice(0, 5);
        formulario.elements['workdayType'].value = jornada.type;
        formulario.elements['contractStartDate'].value = jornada.contractStartDate;
        formulario.elements['contractEndDate'].value = jornada.contractEndDate;
        formulario.querySelectorAll('input[name="activeDays"]').forEach(function (dia) {
            dia.checked = jornada.activeDays.includes(dia.value);
        });
    }

    async function prepararEdicion(boton) {
        boton.disabled = true;
        try {
            const response = await fetch(boton.dataset.editUrl, { headers: { 'Accept': 'application/json' } });
            const body = await response.json().catch(function () { return {}; });
            if (!response.ok) {
                mostrarToast('error', body.detail || error.dataset.defaultMsg);
                return;
            }
            formulario.reset();
            rellenar(body);
            urlEdicion = boton.dataset.editUrl;
            prepararModal();
            abrirModal('employee-modal');
        } catch (e) {
            mostrarToast('error', error.dataset.defaultMsg);
        } finally {
            boton.disabled = false;
        }
    }

    document.addEventListener('click', function (event) {
        if (event.target.closest('[data-employee-new]')) {
            prepararAlta();
            return;
        }
        const editar = event.target.closest('[data-edit-url]');
        if (editar) {
            prepararEdicion(editar);
        }
    });

    formulario.addEventListener('submit', async function (event) {
        event.preventDefault();
        error.hidden = true;
        enviar.disabled = true;
        const editando = urlEdicion !== null;
        try {
            const response = await fetch(editando ? urlEdicion : urlAlta, {
                method: editando ? 'PUT' : 'POST',
                headers: { 'Content-Type': 'application/json', 'Accept': 'application/json' },
                body: JSON.stringify(aJson(formulario))
            });
            const body = await response.json().catch(function () { return {}; });
            if (response.ok) {
                mostrarToastTrasRecarga('ok', body.mensaje);
                location.reload();
                return;
            }
            mostrarError(body.detail || error.dataset.defaultMsg);
        } catch (e) {
            mostrarError(error.dataset.defaultMsg);
        }
        enviar.disabled = false;
    });
});
