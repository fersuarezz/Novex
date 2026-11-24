// Alquiler a una empresa: según se eligen instalación y día, el servidor dice si se puede y cuánto cuesta.
// Con una empresa habitual no hace falta escribir sus datos: se ocultan los de empresa nueva.
document.addEventListener('DOMContentLoaded', function () {
    const formulario = document.querySelector('.rental-form');
    const instalacion = document.getElementById('rental-facility');
    const dia = document.getElementById('rental-date');
    const ayuda = document.getElementById('rental-quote-help');
    const resumen = document.getElementById('rental-quote');
    const enviar = document.getElementById('rental-submit');
    const empresa = document.getElementById('rental-company');
    const empresaNueva = document.getElementById('rental-new-company');
    if (empresa && empresaNueva) {
        const alternarEmpresaNueva = function () {
            const nueva = empresa.value === '';
            empresaNueva.disabled = !nueva;
            empresaNueva.hidden = !nueva;
        };
        empresa.addEventListener('change', alternarEmpresaNueva);
        alternarEmpresaNueva();
    }
    if (!formulario || !instalacion || !dia || !ayuda || !resumen || !enviar) {
        return;
    }
    const textoInicial = ayuda.textContent.trim();
    const plantillas = ayuda.dataset;
    const etiquetaReservas = resumen.querySelector('[data-uses-label]');
    const euros = new Intl.NumberFormat(document.documentElement.lang || 'es', {style: 'currency', currency: 'EUR'});
    let consulta = 0;

    function rellenar(plantilla, valores) {
        return valores.reduce(function (texto, valor, i) {
            return texto.replace('{' + i + '}', valor);
        }, plantilla);
    }

    function poner(selector, importe) {
        resumen.querySelector(selector).textContent = euros.format(importe);
    }

    function pintarError(mensaje) {
        resumen.hidden = true;
        ayuda.textContent = mensaje;
        ayuda.classList.add('is-error');
        dia.setCustomValidity(mensaje);
    }

    function pintar(datos) {
        poner('[data-price]', datos.price);
        poner('[data-uses-charge]', datos.usesCharge);
        poner('[data-deposit]', datos.deposit);
        poner('[data-total]', datos.total);
        etiquetaReservas.textContent = rellenar(etiquetaReservas.dataset.template,
            [datos.affectedBookings, euros.format(datos.usePrice)]);
        ayuda.textContent = datos.affectedBookings > 0
            ? rellenar(plantillas.templateAffected, [datos.affectedBookings])
            : plantillas.templateNone;
        ayuda.classList.remove('is-error');
        dia.setCustomValidity('');
        resumen.hidden = false;
    }

    function reiniciar() {
        consulta++;
        resumen.hidden = true;
        ayuda.textContent = textoInicial;
        ayuda.classList.remove('is-error');
        dia.setCustomValidity('');
    }

    async function consultar() {
        if (!instalacion.value || !dia.value) {
            reiniciar();
            return;
        }
        const numero = ++consulta;
        const parametros = new URLSearchParams({facilityId: instalacion.value, date: dia.value});
        try {
            const respuesta = await fetch(formulario.dataset.quoteUrl + '?' + parametros);
            if (numero !== consulta) {
                return;
            }
            const datos = await respuesta.json();
            if (respuesta.ok) {
                pintar(datos);
            } else {
                pintarError(datos.detail || plantillas.templateError);
            }
        } catch (e) {
            // Sin respuesta no se bloquea el envío: el servidor vuelve a comprobarlo todo al alquilar
            if (numero === consulta) {
                reiniciar();
            }
        }
    }

    instalacion.addEventListener('change', consultar);
    dia.addEventListener('change', consultar);
    consultar();
});
