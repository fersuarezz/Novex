(function () {
    const COLLAPSED_KEY = 'sidebar.collapsed';
    const GROUPS_KEY = 'sidebar.groups';
    const root = document.documentElement;

    function leer(clave) {
        try {
            return localStorage.getItem(clave);
        } catch (e) {
            return null;
        }
    }

    function guardar(clave, valor) {
        try {
            localStorage.setItem(clave, valor);
        } catch (e) { /* almacenamiento no disponible */ }
    }

    function actualizarToggle(boton) {
        const colapsado = root.classList.contains('sidebar-collapsed');
        const etiqueta = colapsado ? boton.dataset.labelExpand : boton.dataset.labelCollapse;
        boton.setAttribute('aria-expanded', String(!colapsado));
        boton.setAttribute('aria-label', etiqueta);
        boton.setAttribute('title', etiqueta);
    }

    function gruposCerrados() {
        try {
            return JSON.parse(leer(GROUPS_KEY)) || [];
        } catch (e) {
            return [];
        }
    }

    function fijarGrupo(boton, abierto) {
        boton.setAttribute('aria-expanded', String(abierto));
        document.getElementById(boton.getAttribute('aria-controls')).hidden = !abierto;
    }

    document.addEventListener('DOMContentLoaded', function () {
        const toggle = document.getElementById('sidebar-toggle');
        actualizarToggle(toggle);
        toggle.addEventListener('click', function () {
            const colapsado = root.classList.toggle('sidebar-collapsed');
            /* En móvil el menú siempre arranca plegado: no se guarda para no alterar el escritorio */
            if (!window.matchMedia('(max-width: 48rem)').matches) {
                guardar(COLLAPSED_KEY, colapsado ? '1' : '0');
            }
            actualizarToggle(toggle);
        });

        const cerrados = gruposCerrados();
        document.querySelectorAll('.sidebar__group-toggle').forEach(function (boton) {
            const id = boton.getAttribute('aria-controls');
            fijarGrupo(boton, !cerrados.includes(id));
            boton.addEventListener('click', function () {
                const abrir = boton.getAttribute('aria-expanded') !== 'true';
                fijarGrupo(boton, abrir);
                const actuales = gruposCerrados().filter(function (g) { return g !== id; });
                if (!abrir) {
                    actuales.push(id);
                }
                guardar(GROUPS_KEY, JSON.stringify(actuales));
            });
        });
    });
})();
