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
    // 'empleado' (jornada vigente), 'jornada' (una jornada concreta) o 'nueva' (jornada en blanco)
    let modo = 'empleado';

    function aJson(form) {
        const datos = new FormData(form);
        const json = Object.fromEntries(datos);
        json.activeDays = datos.getAll('activeDays');
        json.instructor = datos.has('instructor');
        return json;
    }

    function mostrarError(mensaje) {
        error.textContent = mensaje;
        error.hidden = false;
    }

    function tituloEdicion() {
        if (modo === 'jornada') {
            return textos.workdayEditTitle;
        }
        return modo === 'nueva' ? textos.workdayAddTitle : textos.editTitle;
    }

    function prepararModal() {
        const editando = urlEdicion !== null;
        titulo.textContent = editando ? tituloEdicion() : textos.createTitle;
        enviar.textContent = editando ? textos.editSubmit : textos.createSubmit;
        error.hidden = true;
        enviar.disabled = false;
        // Ser entrenador solo se decide al dar de alta
        formulario.querySelectorAll('[data-creation-only]').forEach(function (campo) {
            campo.hidden = editando;
        });
        // La contraseña se pide al dar de alta; al editar el campo está oculto y no debe bloquear el envío
        formulario.querySelectorAll('[data-creation-required]').forEach(function (campo) {
            campo.required = !editando;
        });
    }

    function prepararAlta() {
        formulario.reset();
        urlEdicion = null;
        modo = 'empleado';
        prepararModal();
    }

    function rellenarDatos(empleado) {
        ['nif', 'name', 'surname', 'email'].forEach(function (campo) {
            formulario.elements[campo].value = empleado[campo];
        });
    }

    function rellenarJornada(jornada) {
        formulario.elements['startTime'].value = jornada.startHour.slice(0, 5);
        formulario.elements['workdayType'].value = jornada.type;
        formulario.elements['contractStartDate'].value = jornada.contractStartDate;
        formulario.elements['contractEndDate'].value = jornada.contractEndDate;
        formulario.querySelectorAll('input[name="activeDays"]').forEach(function (dia) {
            dia.checked = jornada.activeDays.includes(dia.value);
        });
    }

    function modoDe(boton) {
        if (boton.dataset.workdayId) {
            return 'jornada';
        }
        return 'workdayNew' in boton.dataset ? 'nueva' : 'empleado';
    }

    function jornadaPara(empleado, boton, modoBoton) {
        if (modoBoton === 'jornada') {
            return empleado.allWorkdays.find(function (w) {
                return String(w.id) === boton.dataset.workdayId;
            });
        }
        return modoBoton === 'nueva' ? null : empleado.currentWorkday;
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
            rellenarDatos(body);
            const modoBoton = modoDe(boton);
            const jornada = jornadaPara(body, boton, modoBoton);
            if (jornada) {
                rellenarJornada(jornada);
            }
            modo = modoBoton;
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

    async function guardar(sobrescrituraConfirmada) {
        const editando = urlEdicion !== null;
        const datos = aJson(formulario);
        if (editando) {
            datos.confirmOverwrite = sobrescrituraConfirmada;
        }
        try {
            const response = await fetch(editando ? urlEdicion : urlAlta, {
                method: editando ? 'PUT' : 'POST',
                headers: { 'Content-Type': 'application/json', 'Accept': 'application/json' },
                body: JSON.stringify(datos)
            });
            const body = await response.json().catch(function () { return {}; });
            if (response.ok) {
                mostrarToastTrasRecarga('ok', body.mensaje);
                location.reload();
                return;
            }
            if (response.status === 409 && editando && !sobrescrituraConfirmada) {
                if (await confirmar(body.detail)) {
                    await guardar(true);
                    return;
                }
            } else {
                mostrarError(body.detail || error.dataset.defaultMsg);
            }
        } catch (e) {
            mostrarError(error.dataset.defaultMsg);
        }
        enviar.disabled = false;
    }

    formulario.addEventListener('submit', function (event) {
        event.preventDefault();
        error.hidden = true;
        enviar.disabled = true;
        guardar(false);
    });
});
