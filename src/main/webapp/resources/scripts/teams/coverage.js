document.addEventListener('DOMContentLoaded', function () {
    const seccion = document.querySelector('.coverage');
    const form = seccion.closest('form');
    const textos = seccion.dataset;
    const checkboxes = form.querySelectorAll('input[name="employeeIds"]');

    function hora(valor) {
        return valor.substring(0, 5);
    }

    function pintar(cobertura) {
        let todoCubierto = true;
        cobertura.days.forEach(function (dia) {
            const fila = seccion.querySelector('tr[data-day="' + dia.day + '"]');
            if (!fila) {
                return;
            }
            const cubierto = dia.gaps.length === 0;
            todoCubierto = todoCubierto && cubierto;

            const estado = fila.querySelector('.coverage-status');
            estado.textContent = cubierto ? textos.coveredMsg : textos.uncoveredMsg;
            estado.className = 'coverage-status ' + (cubierto ? 'ok' : 'error');
            fila.querySelector('.coverage-gaps').textContent = dia.gaps
                .map(function (hueco) { return hora(hueco.start) + ' – ' + hora(hueco.end); })
                .join(', ');
        });

        const resumen = seccion.querySelector('.coverage-summary');
        resumen.textContent = todoCubierto ? textos.okMsg : textos.koMsg;
        resumen.className = 'coverage-summary alert ' + (todoCubierto ? 'ok' : 'error');
    }

    async function actualizar() {
        const ids = Array.from(checkboxes)
            .filter(function (cb) { return cb.checked; })
            .map(function (cb) { return Number(cb.value); });
        try {
            const response = await fetch(textos.url, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json', 'Accept': 'application/json' },
                body: JSON.stringify({ employeeIds: ids })
            });
            const body = await response.json().catch(function () { return {}; });
            if (response.ok) {
                pintar(body);
            } else {
                // ProblemDetail del RestExceptionHandler
                mostrarToast('error', body.detail || textos.errorMsg);
            }
        } catch (e) {
            mostrarToast('error', textos.errorMsg);
        }
    }

    checkboxes.forEach(function (cb) {
        cb.addEventListener('change', actualizar);
    });
    actualizar();
});
