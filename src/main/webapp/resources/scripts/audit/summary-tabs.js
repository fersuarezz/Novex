/*
 * Pestañas de los resúmenes: los enlaces de la navegación pasan a ser pestañas y solo se ve el resumen elegido. La
 * pestaña va en la dirección (#tab=incidents...), así que se conserva al recargar, al compartir el enlace y al cambiar
 * el periodo; no es el id del resumen para que el navegador no baje hasta él. Sin el script son enlaces normales
 * (#incidents...) y se ven todos los resúmenes seguidos.
 */
document.addEventListener('DOMContentLoaded', function () {
    const nav = document.querySelector('[data-summary-tabs]');
    if (!nav) {
        return;
    }
    const tabs = Array.from(nav.querySelectorAll('a[href^="#"]'))
        .filter(function (tab) { return document.getElementById(tab.hash.slice(1)); });
    if (tabs.length === 0) {
        return;
    }
    const rangeForm = document.querySelector('.audit-range');

    nav.setAttribute('role', 'tablist');
    tabs.forEach(function (tab) {
        const panel = document.getElementById(tab.hash.slice(1));
        tab.id = 'tab-' + panel.id;
        tab.setAttribute('role', 'tab');
        tab.setAttribute('aria-controls', panel.id);
        panel.setAttribute('role', 'tabpanel');
        panel.setAttribute('aria-labelledby', tab.id);
    });

    function panelOf(tab) {
        return document.getElementById(tab.getAttribute('aria-controls'));
    }

    function hashOf(tab) {
        return '#tab=' + tab.getAttribute('aria-controls');
    }

    // En pantallas estrechas las pestañas se desplazan en horizontal: la elegida se centra para que se vea
    function revealInNav(tab) {
        if (nav.scrollWidth <= nav.clientWidth) {
            return;
        }
        const navBox = nav.getBoundingClientRect();
        const tabBox = tab.getBoundingClientRect();
        nav.scrollLeft += tabBox.left - navBox.left - (nav.clientWidth - tabBox.width) / 2;
    }

    function select(selected, focus) {
        tabs.forEach(function (tab) {
            const active = tab === selected;
            tab.setAttribute('aria-selected', String(active));
            tab.tabIndex = active ? 0 : -1;
            panelOf(tab).hidden = !active;
        });
        if (focus) {
            selected.focus();
        }
        revealInNav(selected);
        // Sin saltar: replaceState no desplaza la página como lo haría cambiar location.hash
        history.replaceState(null, '', hashOf(selected));
        if (rangeForm) {
            rangeForm.action = rangeForm.action.split('#')[0] + hashOf(selected);
        }
    }

    tabs.forEach(function (tab, index) {
        tab.addEventListener('click', function (event) {
            event.preventDefault();
            select(tab, false);
        });
        // Flechas, Inicio y Fin, como en cualquier grupo de pestañas
        tab.addEventListener('keydown', function (event) {
            let next = null;
            if (event.key === 'ArrowRight') {
                next = tabs[(index + 1) % tabs.length];
            } else if (event.key === 'ArrowLeft') {
                next = tabs[(index - 1 + tabs.length) % tabs.length];
            } else if (event.key === 'Home') {
                next = tabs[0];
            } else if (event.key === 'End') {
                next = tabs[tabs.length - 1];
            }
            if (next) {
                event.preventDefault();
                select(next, true);
            }
        });
    });

    const fromUrl = tabs.find(function (tab) { return hashOf(tab) === location.hash || tab.hash === location.hash; });
    select(fromUrl || tabs[0], false);
    // Con las fuentes ya cargadas las pestañas miden otra cosa: se vuelve a centrar la elegida
    window.addEventListener('load', function () {
        revealInNav(tabs.find(function (tab) { return tab.getAttribute('aria-selected') === 'true'; }));
    }, {once: true});
});
