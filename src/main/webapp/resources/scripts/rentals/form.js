// Alquiler a una empresa: según se eligen instalación y día, el servidor dice si se puede y cuánto cuesta.
// Con una empresa habitual no hace falta escribir sus datos: se ocultan los de empresa nueva.
document.addEventListener('DOMContentLoaded', function () {
    const formulario = document.querySelector('.rental-form');
    const instalacion = document.getElementById('rental-facility');
    const dia = document.getElementById('rental-date');
    const errorDia = document.getElementById('rental-date-error');
    const ayuda = document.getElementById('rental-quote-help');
    const resumen = document.getElementById('rental-quote');
    const enviar = document.getElementById('rental-submit');
    const empresa = document.getElementById('rental-company');
    const empresaNueva = document.getElementById('rental-new-company');
    const cif = document.getElementById('rental-cif');
    const errorCif = document.getElementById('rental-cif-error');

    function mostrarError(caja, campo, mensaje) {
        caja.querySelector('[data-error-text]').textContent = mensaje;
        caja.hidden = false;
        campo.setCustomValidity(mensaje);
    }

    function quitarError(caja, campo) {
        caja.hidden = true;
        campo.setCustomValidity('');
    }

    if (empresa && empresaNueva) {
        const alternarEmpresaNueva = function () {
            const nueva = empresa.value === '';
            empresaNueva.disabled = !nueva;
            empresaNueva.hidden = !nueva;
        };
        empresa.addEventListener('change', alternarEmpresaNueva);
        alternarEmpresaNueva();
    }

    if (cif && errorCif) {
        const cifsHabituales = empresa
            ? Array.from(empresa.options).map(function (opcion) {
                return (opcion.dataset.cif || '').trim().toUpperCase();
            }).filter(Boolean)
            : [];
        const comprobarCif = function () {
            const escrito = cif.value.trim();
            if (escrito && cifsHabituales.includes(escrito.toUpperCase())) {
                mostrarError(errorCif, cif, cif.dataset.templateExists.replace('{0}', escrito));
            } else {
                quitarError(errorCif, cif);
            }
        };
        cif.addEventListener('input', comprobarCif);
        comprobarCif();
    }

    if (!formulario || !instalacion || !dia || !errorDia || !ayuda || !resumen || !enviar) {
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

    function ocultarImporte() {
        resumen.hidden = true;
        ayuda.textContent = textoInicial;
    }

    function pintarError(mensaje) {
        ocultarImporte();
        mostrarError(errorDia, dia, mensaje);
    }

    function pintar(datos) {
        poner('[data-price]', datos.price);
        poner('[data-uses-charge]', datos.usesCharge);
        poner('[data-deposit]', datos.deposit);
        poner('[data-total]', datos.total);
        etiquetaReservas.textContent = rellenar(etiquetaReservas.dataset.template,
            [datos.affectedBookings, euros.format(datos.usePrice)]);
        if (datos.affectedBookings === 0) {
            ayuda.textContent = plantillas.templateNone;
        } else if (datos.affectedBookings === 1) {
            ayuda.textContent = plantillas.templateAffectedOne;
        } else {
            ayuda.textContent = rellenar(plantillas.templateAffectedMany, [datos.affectedBookings]);
        }
        quitarError(errorDia, dia);
        resumen.hidden = false;
    }

    function reiniciar() {
        consulta++;
        ocultarImporte();
        quitarError(errorDia, dia);
    }

    async function pedir(url, parametros) {
        const numero = ++consulta;
        try {
            const respuesta = await fetch(url + '?' + new URLSearchParams(parametros));
            if (numero !== consulta) {
                return null;
            }
            if (respuesta.status === 204) {
                return {ok: true, datos: null};
            }
            return {ok: respuesta.ok, datos: await respuesta.json()};
        } catch (e) {
            // Sin respuesta no se bloquea el envío: el servidor vuelve a comprobarlo todo al alquilar
            if (numero === consulta) {
                reiniciar();
            }
            return null;
        }
    }

    async function consultar() {
        if (!dia.value) {
            reiniciar();
            return;
        }
        if (!instalacion.value) {
            const resultado = await pedir(formulario.dataset.dateCheckUrl, {date: dia.value});
            if (!resultado) {
                return;
            }
            ocultarImporte();
            if (resultado.ok) {
                quitarError(errorDia, dia);
            } else {
                mostrarError(errorDia, dia, resultado.datos.detail || plantillas.templateError);
            }
            return;
        }
        const resultado = await pedir(formulario.dataset.quoteUrl, {facilityId: instalacion.value, date: dia.value});
        if (!resultado) {
            return;
        }
        if (resultado.ok) {
            pintar(resultado.datos);
        } else {
            pintarError(resultado.datos.detail || plantillas.templateError);
        }
    }

    instalacion.addEventListener('change', consultar);
    dia.addEventListener('change', consultar);
    consultar();
});
