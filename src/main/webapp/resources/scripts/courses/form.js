document.addEventListener('DOMContentLoaded', function () {
    const formulario = document.querySelector('.course-form');
    const instalacion = document.getElementById('facility');
    const aforo = document.getElementById('capacity');
    const deslizador = document.getElementById('capacity-range');
    const bloque = document.getElementById('seats');
    const resumen = document.getElementById('capacity-help');
    const medidor = document.getElementById('seats-meter');
    const leyenda = document.getElementById('seats-legend');
    const cursos = document.getElementById('seats-courses');
    const coincidentes = document.getElementById('seats-overlap');
    if (!formulario || !instalacion || !aforo || !deslizador || !bloque || !resumen) {
        return;
    }
    const campos = formulario.elements;
    const plantillas = bloque.dataset;
    const textoInicial = resumen.textContent.trim();

    // Lo que se sabe de la instalación: su aforo y, si el horario está completo, cuántas plazas quedan
    // total: aforo; libres: plazas que puede tener el curso; cursos: los que coinciden; completo: horario conocido
    let modelo = null;
    let consulta = 0;
    let temporizador;

    function rellenar(plantilla, valores) {
        return valores.reduce(function (texto, valor, i) {
            return texto.replace('{' + i + '}', valor);
        }, plantilla);
    }

    function plazasPuestas() {
        const valor = parseInt(aforo.value, 10);
        return isNaN(valor) || valor < 0 ? 0 : valor;
    }

    function resumenDe(m, puestas, excedido) {
        if (excedido) {
            return rellenar(plantillas.templateOver, [puestas, m.libres]);
        }
        if (!m.completo) {
            return rellenar(plantillas.templateCapacity, [m.total]);
        }
        if (m.libres === 0) {
            return plantillas.templateNone;
        }
        return m.cursos.length === 0
            ? rellenar(plantillas.templateFree, [m.libres])
            : rellenar(plantillas.templateShared, [m.libres, m.total]);
    }

    // Dibuja el medidor, la leyenda y los límites de los campos con lo que se sabe y lo escrito
    function pintar() {
        const m = modelo;
        medidor.hidden = leyenda.hidden = !m;
        coincidentes.hidden = !m || m.cursos.length === 0;
        if (!m) {
            resumen.textContent = textoInicial;
            resumen.classList.remove('is-error');
            bloque.classList.remove('is-over');
            aforo.removeAttribute('max');
            aforo.setCustomValidity('');
            deslizador.disabled = true;
            return;
        }

        const puestas = plazasPuestas();
        const ocupadas = m.total - m.libres;
        const excedido = puestas > m.libres;
        const sinSitio = m.completo && m.libres === 0;
        const texto = resumenDe(m, puestas, excedido && !sinSitio);

        medidor.firstElementChild.style.setProperty('--w', m.total ? ocupadas * 100 / m.total : 0);
        medidor.lastElementChild.style.setProperty('--w',
            m.total ? Math.min(puestas, m.total - ocupadas) * 100 / m.total : 0);
        bloque.classList.toggle('is-over', excedido);

        const entradas = {
            taken: [m.completo && ocupadas > 0, plantillas.templateTaken, ocupadas],
            mine: [puestas > 0, plantillas.templateMine, puestas],
            free: [m.completo, plantillas.templateFreeSeats, Math.max(m.libres - puestas, 0)]
        };
        leyenda.querySelectorAll('[data-legend]').forEach(function (item) {
            const entrada = entradas[item.dataset.legend];
            item.hidden = !entrada[0];
            item.textContent = rellenar(entrada[1], [entrada[2]]);
        });

        cursos.replaceChildren.apply(cursos, m.cursos.map(function (nombre) {
            const chip = document.createElement('li');
            chip.className = 'chip';
            chip.textContent = nombre;
            return chip;
        }));

        resumen.textContent = texto;
        resumen.classList.toggle('is-error', excedido || sinSitio);
        // Con el aforo agotado no hay valor válido: el navegador muestra el motivo al enviar
        aforo.max = m.libres;
        aforo.setCustomValidity(sinSitio || excedido ? texto : '');

        deslizador.disabled = m.libres < 1;
        deslizador.max = Math.max(m.libres, 1);
        deslizador.value = Math.min(Math.max(puestas, 1), deslizador.max);
    }

    function limitarPorInstalacion() {
        const opcion = instalacion.selectedOptions[0];
        const total = opcion && opcion.dataset.capacity ? parseInt(opcion.dataset.capacity, 10) : 0;
        modelo = total ? {total: total, libres: total, cursos: [], completo: false} : null;
        pintar();
    }

    // Con instalación y horario completos, el servidor dice cuántas plazas quedan según los cursos que coinciden
    function horarioCompleto() {
        const dias = formulario.querySelectorAll('input[name="days"]:checked');
        return instalacion.value && campos.startDate.value && campos.endDate.value
            && campos.startTime.value && campos.durationMin.value && dias.length > 0;
    }

    async function consultarDisponibilidad() {
        const numero = ++consulta;
        const parametros = new URLSearchParams({
            facilityId: instalacion.value,
            startDate: campos.startDate.value,
            endDate: campos.endDate.value,
            startTime: campos.startTime.value,
            durationMin: campos.durationMin.value
        });
        formulario.querySelectorAll('input[name="days"]:checked').forEach(function (dia) {
            parametros.append('days', dia.value);
        });
        try {
            const respuesta = await fetch(formulario.dataset.seatsUrl + '?' + parametros);
            if (numero !== consulta) {
                return;
            }
            if (respuesta.ok) {
                const datos = await respuesta.json();
                modelo = {total: datos.facilityCapacity, libres: datos.available, cursos: datos.overlapping, completo: true};
                pintar();
            } else {
                limitarPorInstalacion();
            }
        } catch (e) {
            if (numero === consulta) {
                limitarPorInstalacion();
            }
        }
    }

    function actualizar() {
        limitarPorInstalacion();
        clearTimeout(temporizador);
        if (horarioCompleto()) {
            temporizador = setTimeout(consultarDisponibilidad, 200);
        } else {
            consulta++;
        }
    }

    ['facilityId', 'startDate', 'endDate', 'startTime', 'durationMin'].forEach(function (nombre) {
        campos[nombre].addEventListener('change', actualizar);
    });
    formulario.querySelectorAll('input[name="days"]').forEach(function (dia) {
        dia.addEventListener('change', actualizar);
    });
    aforo.addEventListener('input', pintar);
    deslizador.addEventListener('input', function () {
        aforo.value = deslizador.value;
        pintar();
    });
    actualizar();
});
