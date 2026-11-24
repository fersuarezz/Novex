// Generar recibos, reclamar los devueltos, exportar lotes y cargar la respuesta del banco se piden a la API; al terminar
// se recarga la página
// para ver los datos reales
document.addEventListener('DOMContentLoaded', function () {
    const pagina = document.getElementById('receipt-texts');
    if (!pagina) {
        return;
    }
    const textos = pagina.dataset;

    function formatear(plantilla, valores) {
        return plantilla.replace(/\{(\d+)\}/g, function (todo, indice) {
            return valores[indice];
        });
    }

    function plural(cantidad, uno, varios) {
        return formatear(cantidad === 1 ? uno : varios, [cantidad]);
    }

    async function detalleError(response) {
        const body = await response.json().catch(function () { return {}; });
        return body.detail || textos.errorMsg;
    }

    // Generar recibos: las cuotas de cada cliente, con su botón y, para hacerlo con las marcadas, casillas para marcar
    // filas o todas. Si se ha hecho algo, al cerrar se recarga la lista.
    // Los mensajes se muestran en la fila porque los avisos emergentes quedan detrás del diálogo.
    const generar = document.getElementById('generate-modal');
    let generados = 0;

    /**
     * Genera las cuotas del cliente de la fila del botón. Devuelve si ha ido bien.
     */
    async function ejecutar(boton) {
        const url = textos.generateUrl + '?clientId=' + encodeURIComponent(boton.dataset.generate);
        const fila = boton.closest('tr');
        const mensaje = fila.querySelector('[data-generate-msg]');
        const casilla = fila.querySelector('[data-select]');
        mensaje.classList.remove('is-error');
        mensaje.textContent = '';
        boton.disabled = true;
        try {
            const response = await fetch(url, {
                method: 'POST',
                headers: { 'Accept': 'application/json' }
            });
            if (!response.ok) {
                mensaje.textContent = await detalleError(response);
                mensaje.classList.add('is-error');
                boton.disabled = false;
                return false;
            }
            const body = await response.json();
            mensaje.textContent = body.mensaje;
            generados++;
            // Hecho: la fila ya no cuenta para "los marcados"
            if (casilla) {
                casilla.checked = false;
                casilla.disabled = true;
            }
            fila.querySelector('[data-generated]').hidden = false;
            boton.remove();
            return true;
        } catch (e) {
            mensaje.textContent = textos.errorMsg;
            mensaje.classList.add('is-error');
            boton.disabled = false;
            return false;
        }
    }

    generar.addEventListener('click', async function (event) {
        const boton = event.target.closest('[data-generate]');
        if (!boton) {
            return;
        }
        await ejecutar(boton);
        actualizarMarcados();
    });

    // Marcar todas y generar las marcadas
    const grupo = generar.querySelector('[data-bulk-group]');
    const todas = grupo ? grupo.querySelector('[data-select-all]') : null;
    const accion = grupo ? grupo.querySelector('[data-bulk]') : null;
    const casillasGenerar = Array.from(generar.querySelectorAll('[data-bulk-rows] [data-select]'));

    function pendientesDeGenerar() {
        return casillasGenerar.filter(function (casilla) { return !casilla.disabled; });
    }

    function actualizarMarcados() {
        if (!grupo) {
            return;
        }
        const pendientes = pendientesDeGenerar();
        const marcadas = pendientes.filter(function (casilla) { return casilla.checked; }).length;
        todas.checked = pendientes.length > 0 && marcadas === pendientes.length;
        todas.indeterminate = marcadas > 0 && marcadas < pendientes.length;
        todas.disabled = pendientes.length === 0;
        accion.disabled = marcadas === 0;
    }

    if (grupo) {
        todas.addEventListener('change', function () {
            pendientesDeGenerar().forEach(function (casilla) { casilla.checked = todas.checked; });
            actualizarMarcados();
        });
        casillasGenerar.forEach(function (casilla) {
            casilla.addEventListener('change', actualizarMarcados);
        });
        accion.addEventListener('click', async function () {
            const marcadas = pendientesDeGenerar().filter(function (casilla) { return casilla.checked; });
            accion.disabled = true;
            todas.disabled = true;
            // De uno en uno, para que cada fila muestre su resultado y un error no pare los demás
            for (const casilla of marcadas) {
                await ejecutar(casilla.closest('tr').querySelector('[data-generate]'));
            }
            actualizarMarcados();
        });
        actualizarMarcados();
    }

    generar.addEventListener('close', function () {
        if (generados > 0) {
            window.location.reload();
        }
    });

    // Recibos incorrientes: se reclaman los devueltos marcados, de uno en uno para que cada fila muestre su resultado y
    // un error no pare los demás. Si se ha reclamado alguno, al cerrar se recarga la lista.
    const devueltos = document.getElementById('returned-modal');
    const barraDevueltos = devueltos.querySelector('[data-returned-toolbar]');
    if (barraDevueltos) {
        const marcarTodos = barraDevueltos.querySelector('[data-select-all]');
        const reclamarMarcados = barraDevueltos.querySelector('[data-bulk]');
        const casillasDevueltos = Array.from(devueltos.querySelectorAll('tbody [data-select]'));
        let reclamados = 0;

        function pendientesDeReclamar() {
            return casillasDevueltos.filter(function (casilla) { return !casilla.disabled; });
        }

        function actualizarDevueltos() {
            const pendientes = pendientesDeReclamar();
            const marcadas = pendientes.filter(function (casilla) { return casilla.checked; }).length;
            marcarTodos.checked = pendientes.length > 0 && marcadas === pendientes.length;
            marcarTodos.indeterminate = marcadas > 0 && marcadas < pendientes.length;
            marcarTodos.disabled = pendientes.length === 0;
            reclamarMarcados.disabled = marcadas === 0;
        }

        async function reclamar(casilla) {
            const fila = casilla.closest('tr');
            const mensaje = fila.querySelector('[data-generate-msg]');
            mensaje.classList.remove('is-error');
            mensaje.textContent = '';
            try {
                const response = await fetch(textos.receiptsUrl + encodeURIComponent(casilla.value) + '/reclaim', {
                    method: 'POST',
                    headers: { 'Accept': 'application/json' }
                });
                if (!response.ok) {
                    mensaje.textContent = await detalleError(response);
                    mensaje.classList.add('is-error');
                    return;
                }
                reclamados++;
                casilla.checked = false;
                casilla.disabled = true;
                fila.querySelector('[data-generated]').hidden = false;
            } catch (e) {
                mensaje.textContent = textos.errorMsg;
                mensaje.classList.add('is-error');
            }
        }

        marcarTodos.addEventListener('change', function () {
            pendientesDeReclamar().forEach(function (casilla) { casilla.checked = marcarTodos.checked; });
            actualizarDevueltos();
        });
        casillasDevueltos.forEach(function (casilla) {
            casilla.addEventListener('change', actualizarDevueltos);
        });
        reclamarMarcados.addEventListener('click', async function () {
            const marcadas = pendientesDeReclamar().filter(function (casilla) { return casilla.checked; });
            if (marcadas.length === 0
                || !(await confirmar(formatear(textos.reclaimConfirmMsg, [marcadas.length])))) {
                return;
            }
            reclamarMarcados.disabled = true;
            marcarTodos.disabled = true;
            for (const casilla of marcadas) {
                await reclamar(casilla);
            }
            actualizarDevueltos();
        });
        devueltos.addEventListener('close', function () {
            if (reclamados > 0) {
                window.location.reload();
            }
        });
        actualizarDevueltos();
    }

    // Cargar la respuesta del banco a un lote: se sube el fichero y se recarga para ver los recibos cobrados y devueltos
    const dialogoRespuesta = document.getElementById('response-modal');
    const ficheroRespuesta = dialogoRespuesta.querySelector('[data-response-file]');
    const botonRespuesta = dialogoRespuesta.querySelector('[data-load-response]');
    const errorRespuesta = dialogoRespuesta.querySelector('[data-response-error]');
    const zonaRespuesta = dialogoRespuesta.querySelector('[data-response-drop]');
    const nombreRespuesta = dialogoRespuesta.querySelector('[data-response-file-name]');

    function ficheroElegido() {
        const hay = ficheroRespuesta.files.length > 0;
        errorRespuesta.hidden = true;
        botonRespuesta.disabled = !hay;
        nombreRespuesta.textContent = hay ? ficheroRespuesta.files[0].name : nombreRespuesta.dataset.empty;
        zonaRespuesta.classList.toggle('has-file', hay);
    }

    ficheroRespuesta.addEventListener('change', ficheroElegido);

    // Soltar un fichero en la zona equivale a elegirlo; solo se toma el primero
    zonaRespuesta.addEventListener('dragover', function (event) {
        event.preventDefault();
        zonaRespuesta.classList.add('is-dragging');
    });
    zonaRespuesta.addEventListener('dragleave', function () {
        zonaRespuesta.classList.remove('is-dragging');
    });
    zonaRespuesta.addEventListener('drop', function (event) {
        event.preventDefault();
        zonaRespuesta.classList.remove('is-dragging');
        if (event.dataTransfer.files.length === 0) {
            return;
        }
        const seleccion = new DataTransfer();
        seleccion.items.add(event.dataTransfer.files[0]);
        ficheroRespuesta.files = seleccion.files;
        ficheroElegido();
    });

    botonRespuesta.addEventListener('click', async function () {
        if (ficheroRespuesta.files.length === 0) {
            return;
        }
        const datos = new FormData();
        datos.append('file', ficheroRespuesta.files[0]);
        errorRespuesta.hidden = true;
        botonRespuesta.disabled = true;
        try {
            const response = await fetch(textos.responseUrl, {
                method: 'POST',
                headers: { 'Accept': 'application/json' },
                body: datos
            });
            if (!response.ok) {
                errorRespuesta.textContent = await detalleError(response);
                errorRespuesta.hidden = false;
                botonRespuesta.disabled = false;
                return;
            }
            const body = await response.json();
            mostrarToastTrasRecarga('ok', body.mensaje);
            window.location.reload();
        } catch (e) {
            errorRespuesta.textContent = textos.errorMsg;
            errorRespuesta.hidden = false;
            botonRespuesta.disabled = false;
        }
    });

    // Crear lote: al menos un recibo y todos de la misma entidad; al marcar uno se bloquean los de otras entidades.
    // El lote se exporta al crearlo: se descarga el ZIP con las órdenes SEPA y se recarga para ver los recibos emitidos
    const dialogoLote = document.getElementById('batch-modal');
    const botonLote = dialogoLote.querySelector('[data-create-batch]');
    if (!botonLote) {
        return;
    }
    const casillas = Array.from(dialogoLote.querySelectorAll('[data-batch-receipt]'));
    const entidades = Array.from(dialogoLote.querySelectorAll('[data-select-bank]'));
    const contador = dialogoLote.querySelector('[data-batch-counter]');
    const errorLote = dialogoLote.querySelector('[data-batch-error]');
    // Casilla de los recibos reclamados: se genera su reemisión y va en el lote sea cual sea su entidad
    const incluirReclamados = dialogoLote.querySelector('[data-include-reclaimed]');
    const reclamados = incluirReclamados ? Number(incluirReclamados.dataset.count) : 0;

    function seleccionados() {
        return casillas.filter(function (casilla) { return casilla.checked; });
    }

    function deEntidad(entidad) {
        return casillas.filter(function (casilla) { return casilla.dataset.bank === entidad; });
    }

    function actualizar() {
        const marcados = seleccionados();
        const elegida = marcados.length > 0 ? marcados[0].dataset.bank : null;
        casillas.forEach(function (casilla) {
            casilla.disabled = elegida !== null && casilla.dataset.bank !== elegida;
        });
        entidades.forEach(function (todas) {
            const suyas = deEntidad(todas.dataset.selectBank);
            const marcadas = suyas.filter(function (casilla) { return casilla.checked; }).length;
            todas.disabled = elegida !== null && todas.dataset.selectBank !== elegida;
            todas.checked = marcadas === suyas.length;
            todas.indeterminate = marcadas > 0 && marcadas < suyas.length;
        });
        const total = marcados.length + (incluyeReclamados() ? reclamados : 0);
        botonLote.disabled = total === 0;
        contador.textContent = plural(total, textos.selectedOneMsg, textos.selectedManyMsg);
    }

    function incluyeReclamados() {
        return incluirReclamados !== null && incluirReclamados.checked;
    }

    entidades.forEach(function (todas) {
        todas.addEventListener('change', function () {
            deEntidad(todas.dataset.selectBank).forEach(function (casilla) { casilla.checked = todas.checked; });
            actualizar();
        });
    });
    casillas.forEach(function (casilla) { casilla.addEventListener('change', actualizar); });
    if (incluirReclamados) {
        incluirReclamados.addEventListener('change', actualizar);
    }
    actualizar();

    botonLote.addEventListener('click', async function () {
        const ids = seleccionados().map(function (casilla) { return Number(casilla.value); });
        const incluir = incluyeReclamados();
        const total = ids.length + (incluir ? reclamados : 0);
        if (total === 0) {
            return;
        }
        errorLote.hidden = true;
        botonLote.disabled = true;
        try {
            const response = await fetch(textos.batchUrl, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json', 'Accept': 'application/zip, application/json' },
                body: JSON.stringify({ receiptIds: ids, includeReclaimed: incluir })
            });
            if (!response.ok) {
                errorLote.textContent = await detalleError(response);
                errorLote.hidden = false;
                actualizar();
                return;
            }
            const lote = response.headers.get('X-Batch-Id');
            const enlace = document.createElement('a');
            enlace.href = URL.createObjectURL(await response.blob());
            enlace.download = 'lote-' + lote + '.zip';
            document.body.appendChild(enlace);
            enlace.click();
            enlace.remove();

            // Se espera a que el navegador empiece la descarga antes de recargar
            mostrarToastTrasRecarga('ok', formatear(
                    total === 1 ? textos.exportedOneMsg : textos.exportedManyMsg, [lote, total]));
            setTimeout(function () {
                URL.revokeObjectURL(enlace.href);
                window.location.reload();
            }, 1000);
        } catch (e) {
            errorLote.textContent = textos.errorMsg;
            errorLote.hidden = false;
            actualizar();
        }
    });
});
