document.addEventListener('DOMContentLoaded', function () {
    const chips = document.querySelectorAll('[data-filter]');
    const filas = document.querySelectorAll('tr[data-status]');
    const vacio = document.querySelector('[data-filter-empty]');

    // Muestra solo los cursos del estado elegido ("ALL" = todos)
    chips.forEach(function (chip) {
        chip.addEventListener('click', function () {
            const filtro = chip.dataset.filter;
            chips.forEach(function (c) {
                c.setAttribute('aria-pressed', String(c === chip));
            });
            let visibles = 0;
            filas.forEach(function (fila) {
                const mostrar = filtro === 'ALL' || fila.dataset.status === filtro;
                fila.hidden = !mostrar;
                if (mostrar) {
                    visibles++;
                }
            });
            if (vacio) {
                vacio.hidden = visibles > 0;
            }
        });
    });
});
