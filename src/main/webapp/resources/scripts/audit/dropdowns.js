/*
 * Menús desplegables hechos con <details data-dropdown> (filtros y exportar). Como el de las incidencias, pero con
 * varios en la misma página: se cierran al pulsar fuera o con Escape, y al abrir uno se cierran los demás.
 */
document.addEventListener('DOMContentLoaded', function () {
    const menus = Array.from(document.querySelectorAll('[data-dropdown]'));
    if (menus.length === 0) {
        return;
    }

    menus.forEach(function (menu) {
        menu.addEventListener('toggle', function () {
            if (menu.open) {
                menus.filter(function (other) { return other !== menu; })
                    .forEach(function (other) { other.open = false; });
            }
        });
    });

    document.addEventListener('click', function (event) {
        menus.forEach(function (menu) {
            if (menu.open && !menu.contains(event.target)) {
                menu.open = false;
            }
        });
    });

    document.addEventListener('keydown', function (event) {
        if (event.key !== 'Escape') {
            return;
        }
        menus.forEach(function (menu) {
            if (menu.open) {
                menu.open = false;
                menu.querySelector('summary').focus();
            }
        });
    });
});
