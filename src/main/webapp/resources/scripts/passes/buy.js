document.addEventListener('DOMContentLoaded', function () {
    const pagina = document.getElementById('pass-buy');
    if (!pagina) {
        return;
    }
    const textos = pagina.dataset;
    const instalacion = pagina.querySelector('select[name="facilityType"]');
    const tipo = pagina.querySelector('select[name="uses"]');
    const tabla = pagina.querySelector('[data-cart]');
    const vacio = pagina.querySelector('[data-cart-empty]');
    const resumen = pagina.querySelector('[data-summary]');
    const pagar = pagina.querySelector('[data-pay]');

    const idioma = document.documentElement.lang || 'es';
    const euros = new Intl.NumberFormat(idioma, { style: 'currency', currency: 'EUR' });
    const porcentaje = new Intl.NumberFormat(idioma, { style: 'percent', maximumFractionDigits: 2 });

    let pack = [];
    // Último pack con precio, para volver a él si la API rechaza un cambio
    let valido = { pack: [], compra: null };
    // Para descartar respuestas de precio que llegan después de otra más reciente
    let peticion = 0;

    function enviar(url, bonos) {
        return fetch(url, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json', 'Accept': 'application/json' },
            body: JSON.stringify(bonos.map(function (b) {
                return { facilityType: b.facilityType, uses: b.uses };
            }))
        });
    }

    function pintarPack(precios) {
        const filas = tabla.tBodies[0];
        filas.replaceChildren();
        pack.forEach(function (bono, i) {
            const fila = filas.insertRow();
            fila.insertCell().textContent = bono.facilityLabel;
            fila.insertCell().textContent = bono.usesLabel;
            const precio = fila.insertCell();
            precio.className = 'col-price';
            precio.textContent = precios ? euros.format(precios[i]) : '…';
            const acciones = fila.insertCell();
            acciones.className = 'col-actions';
            const quitar = document.createElement('button');
            quitar.type = 'button';
            quitar.className = 'btn-icon';
            quitar.dataset.remove = i;
            quitar.title = textos.removeLabel;
            quitar.setAttribute('aria-label', textos.removeLabel);
            quitar.innerHTML = '<i class="fa-solid fa-trash" aria-hidden="true"></i>';
            acciones.appendChild(quitar);
        });
        tabla.hidden = pack.length === 0;
        vacio.hidden = pack.length > 0;
    }

    function pintarResumen(compra) {
        resumen.querySelectorAll('[data-discount]').forEach(function (e) { e.remove(); });
        if (!compra) {
            resumen.hidden = true;
            return;
        }
        resumen.querySelector('[data-subtotal]').textContent = euros.format(compra.subtotal);
        const total = resumen.querySelector('dt.price-summary__total');
        compra.discounts.forEach(function (d) {
            const nombre = document.createElement('dt');
            nombre.dataset.discount = '';
            nombre.textContent = d.description + ' (' + porcentaje.format(d.percent) + ')';
            const importe = document.createElement('dd');
            importe.dataset.discount = '';
            importe.className = 'price-summary__discount';
            importe.textContent = '−' + euros.format(d.amount);
            resumen.insertBefore(nombre, total);
            resumen.insertBefore(importe, total);
        });
        resumen.querySelector('[data-total]').textContent = euros.format(compra.total);
        resumen.hidden = false;
    }

    function pintar(compra) {
        pintarPack(compra && compra.passes.map(function (p) { return p.price; }));
        pintarResumen(compra);
        pagar.disabled = !compra;
    }

    // Repinta el pack y pide su precio; si la API lo rechaza, se vuelve al último pack con precio
    async function actualizar() {
        const esta = ++peticion;
        pintar(null);
        if (pack.length === 0) {
            valido = { pack: [], compra: null };
            return;
        }
        let error;
        try {
            const response = await enviar(textos.priceUrl, pack);
            const body = await response.json().catch(function () { return {}; });
            if (response.ok) {
                if (esta === peticion) {
                    valido = { pack: pack.slice(), compra: body };
                    pintar(body);
                }
                return;
            }
            error = body.detail;
        } catch (e) {
            // sin respuesta: se avisa con el mensaje genérico
        }
        if (esta === peticion) {
            mostrarToast('error', error || textos.errorMsg);
            pack = valido.pack.slice();
            pintar(valido.compra);
        }
    }

    pagina.addEventListener('click', async function (event) {
        if (event.target.closest('[data-add]')) {
            const opcion = tipo.selectedOptions[0];
            pack.push({
                facilityType: instalacion.value,
                facilityLabel: instalacion.selectedOptions[0].textContent.trim(),
                uses: Number(tipo.value),
                usesLabel: opcion.dataset.label
            });
            actualizar();
            return;
        }

        const quitar = event.target.closest('[data-remove]');
        if (quitar) {
            pack.splice(Number(quitar.dataset.remove), 1);
            actualizar();
            return;
        }

        if (event.target.closest('[data-pay]')) {
            pagar.disabled = true;
            try {
                const response = await enviar(textos.buyUrl, pack);
                const body = await response.json().catch(function () { return {}; });
                if (response.ok) {
                    mostrarToastTrasRecarga('ok', body.mensaje);
                    window.location.href = textos.listUrl;
                    return;
                }
                mostrarToast('error', body.detail || textos.errorMsg);
            } catch (e) {
                mostrarToast('error', textos.errorMsg);
            }
            pagar.disabled = false;
        }
    });
});
