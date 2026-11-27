// Cancelar una reserva: se pide confirmación con lo que pasará (devolución del uso, grupo, penalización)
document.addEventListener('submit', async function (event) {
    const form = event.target.closest('[data-cancel-form]');
    if (!form || form.dataset.confirmed === '1') {
        return;
    }
    event.preventDefault();
    if (await confirmar(form.dataset.confirm)) {
        form.dataset.confirmed = '1';
        form.querySelector('button[type="submit"]').disabled = true;
        form.submit();
    }
});

// Lista de instalaciones: filtro por tipo y búsqueda por nombre (sin distinguir mayúsculas ni tildes)
document.addEventListener('DOMContentLoaded', function () {
    const chips = document.querySelectorAll('[data-facility-filter]');
    const buscador = document.querySelector('[data-facility-search]');
    const opciones = document.querySelectorAll('[data-facility-row]');
    const vacio = document.querySelector('[data-facility-empty]');
    if (!opciones.length) {
        return;
    }

    function normalizar(texto) {
        return texto.normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase();
    }

    let tipo = 'ALL';
    function aplicar() {
        const texto = buscador ? normalizar(buscador.value.trim()) : '';
        let visibles = 0;
        opciones.forEach(function (opcion) {
            const mostrar = (tipo === 'ALL' || opcion.dataset.type === tipo)
                && normalizar(opcion.dataset.name).includes(texto);
            opcion.hidden = !mostrar;
            if (mostrar) {
                visibles++;
            }
        });
        if (vacio) {
            vacio.hidden = visibles > 0;
        }
    }

    chips.forEach(function (chip) {
        chip.addEventListener('click', function () {
            tipo = chip.dataset.facilityFilter;
            chips.forEach(function (c) {
                c.setAttribute('aria-pressed', String(c === chip));
            });
            aplicar();
        });
    });
    if (buscador) {
        buscador.addEventListener('input', aplicar);
    }
});
