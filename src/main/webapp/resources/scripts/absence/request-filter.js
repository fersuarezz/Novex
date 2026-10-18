document.addEventListener('DOMContentLoaded', function () {
    const chips = document.querySelectorAll('[data-filter]');
    const items = document.querySelectorAll('.request-item[data-status]');
    const empty = document.querySelector('[data-filter-empty]');

    // Muestra solo las solicitudes del estado elegido ("ALL" = todas)
    chips.forEach(function (chip) {
        chip.addEventListener('click', function () {
            const filter = chip.dataset.filter;
            chips.forEach(function (c) {
                c.setAttribute('aria-pressed', String(c === chip));
            });
            let visibles = 0;
            items.forEach(function (item) {
                const show = filter === 'ALL' || item.dataset.status === filter;
                item.hidden = !show;
                if (show) {
                    visibles++;
                }
            });
            if (empty) {
                empty.hidden = visibles > 0;
            }
        });
    });
});
