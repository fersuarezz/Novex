/*
 * Mapa de instalaciones (Leaflet).
 *
 * Los datos salen de las fichas ocultas de map.jsp (<article class="facility-card">, atributos data-*),
 * así que el mapa muestra exactamente las instalaciones que ha devuelto el servidor, con los filtros ya aplicados.
 *
 *   1. crearMapa: mapa base de OpenStreetMap centrado en el club.
 *   2. dibujarInstalacion, por cada ficha con coordenadas: su contorno (o un círculo si no lo tiene)
 *      del color de su estado, un borde azul discontinuo si el usuario tiene una reserva más tarde
 *      y una etiqueta con su icono y su nombre.
 *   3. encuadrar: ajusta el zoom para que se vean todas.
 *
 * Al pulsar una instalación, abrirDialogo muestra su ficha en el diálogo #facility-modal.
 */
document.addEventListener('DOMContentLoaded', function () {
    const contenedor = document.getElementById('facility-map');
    if (!contenedor || typeof L === 'undefined') {
        return;
    }

    // Recinto del club (Grupo Covadonga, Gijón): vista inicial y la que queda si no hay instalaciones
    const CENTRO_CLUB = [43.5322, -5.6390];
    // Icono de cada tipo de instalación; los tipos nuevos usan el genérico
    const ICONOS = {
        BASKETBALL: 'fa-basketball',
        COURT: 'fa-table-tennis-paddle-ball',
        FOOTBALL: 'fa-futbol',
        GYM: 'fa-dumbbell',
        HALL: 'fa-building',
        NON_BOOKABLE: 'fa-bell-concierge',
        POOL: 'fa-person-swimming',
        TENNIS: 'fa-table-tennis-paddle-ball'
    };
    const ICONO_GENERICO = 'fa-location-dot';
    // Los nombres más largos se parten en dos líneas
    const LETRAS_POR_LINEA = 19;
    // Separación mínima, en píxeles, entre una etiqueta con nombre y lo que tenga alrededor
    const MARGEN_ETIQUETAS = 3;
    // Radio del círculo de las instalaciones que no tienen contorno
    const RADIO_ZONA_METROS = 45;

    const estilos = getComputedStyle(contenedor);

    const dialogo = document.getElementById('facility-modal');
    const titulo = dialogo.querySelector('.modal__title');
    const detalle = dialogo.querySelector('[data-facility-detail]');
    const reservar = dialogo.querySelector('[data-facility-book]');
    const masInfo = dialogo.querySelector('[data-facility-info]');

    const mapa = crearMapa();
    const posiciones = [];
    const etiquetas = [];
    document.querySelectorAll('.facility-card[data-lat]').forEach(function (tarjeta) {
        posiciones.push(...dibujarInstalacion(tarjeta));
    });
    encuadrar(posiciones);
    mapa.on('zoomend', colocarEtiquetas);
    colocarEtiquetas();

    // ---------- 1. Mapa base ----------

    function crearMapa() {
        // Leaflet necesita una vista antes de añadir capas; encuadrar() la ajusta después
        const nuevo = L.map(contenedor, { scrollWheelZoom: false, zoomControl: false, maxZoom: 19, zoomSnap: .25 })
            .setView(CENTRO_CLUB, 18);
        L.control.zoom({ position: 'bottomright' }).addTo(nuevo);
        // Capa propia para que ninguna zona vecina tape el borde de "tu reserva más tarde"
        nuevo.createPane('reservasPropias').style.zIndex = 450;
        // Mapa base de OpenStreetMap (no necesita clave de API)
        L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
            maxZoom: 19,
            attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
        }).addTo(nuevo);

        // La rueda del ratón solo hace zoom después de pulsar en el mapa, para no atrapar el scroll de la página
        nuevo.on('click', function () { nuevo.scrollWheelZoom.enable(); });
        nuevo.on('mouseout', function () { nuevo.scrollWheelZoom.disable(); });
        return nuevo;
    }

    // ---------- 2. Instalaciones ----------

    /** Dibuja la instalación de la ficha y devuelve las coordenadas que ocupa, para el encuadre. */
    function dibujarInstalacion(tarjeta) {
        const centro = [parseFloat(tarjeta.dataset.lat), parseFloat(tarjeta.dataset.lng)];
        const contorno = contornoDe(tarjeta);
        const color = colorDe(tarjeta.dataset.status);

        // Polígono con el contorno real o, si no lo hay, círculo en el centro
        function forma(opciones) {
            return contorno
                ? L.polygon(contorno, opciones)
                : L.circle(centro, Object.assign({ radius: RADIO_ZONA_METROS }, opciones));
        }

        forma({ color: color, weight: 2, opacity: 1, lineJoin: 'round', fillColor: color, fillOpacity: .55 })
            .on('click', function (event) {
                // Que el clic no llegue también al mapa (activaría el zoom con la rueda)
                L.DomEvent.stopPropagation(event);
                abrirDialogo(tarjeta);
            })
            .addTo(mapa);

        // Si el usuario tiene una reserva más tarde (no en curso: entonces la zona ya es azul, estado MINE),
        // borde azul discontinuo sobre una línea blanca, para que los huecos se vean igual en todo el contorno
        if (tarjeta.dataset.reserved === 'true' && tarjeta.dataset.status !== 'MINE') {
            forma({ pane: 'reservasPropias', color: '#ffffff', weight: 5, opacity: 1, fill: false, interactive: false })
                .addTo(mapa);
            forma({
                pane: 'reservasPropias', color: colorDe('MINE'), weight: 4, opacity: 1, dashArray: '10 6',
                lineCap: 'butt', fill: false, interactive: false
            }).addTo(mapa);
        }

        // Etiqueta para reconocerla sin abrirla: el icono dice qué es y su color, en qué estado está
        const etiqueta = crearEtiqueta(tarjeta, color);
        etiquetas.push(etiqueta);
        L.marker(centro, {
            icon: L.divIcon({ className: 'facility-map__label-anchor', iconSize: null, html: etiqueta }),
            alt: nombreDe(tarjeta),
            riseOnHover: true
        })
            .on('click', function (event) {
                L.DomEvent.stopPropagation(event);
                abrirDialogo(tarjeta);
            })
            .addTo(mapa);

        return contorno || [centro];
    }

    /** Crea la etiqueta con elementos del DOM: el nombre de una instalación nunca se interpreta como HTML. */
    function crearEtiqueta(tarjeta, color) {
        const etiqueta = document.createElement('span');
        etiqueta.className = 'facility-map__tag';

        const icono = document.createElement('span');
        icono.className = 'facility-map__tag-icon';
        icono.style.background = color;
        const dibujo = document.createElement('i');
        dibujo.className = 'fa-solid ' + (ICONOS[tarjeta.dataset.type] || ICONO_GENERICO);
        dibujo.setAttribute('aria-hidden', 'true');
        icono.append(dibujo);

        const nombre = document.createElement('span');
        nombre.className = 'facility-map__tag-name';
        nombre.textContent = enDosLineas(nombreDe(tarjeta).trim());

        etiqueta.append(icono, nombre);
        return etiqueta;
    }

    /** Parte un nombre largo por el espacio que deja las dos líneas más parejas. */
    function enDosLineas(nombre) {
        if (nombre.length <= LETRAS_POR_LINEA || !nombre.includes(' ')) {
            return nombre;
        }
        const mitad = nombre.length / 2;
        let corte = -1;
        for (let i = nombre.indexOf(' '); i !== -1; i = nombre.indexOf(' ', i + 1)) {
            if (corte === -1 || Math.abs(i - mitad) < Math.abs(corte - mitad)) {
                corte = i;
            }
        }
        return nombre.slice(0, corte) + '\n' + nombre.slice(corte + 1);
    }

    /** Deja el nombre solo en las etiquetas donde cabe; en las demás queda el icono, y el nombre sale al pasar el ratón. */
    function colocarEtiquetas() {
        etiquetas.forEach(function (etiqueta) {
            etiqueta.classList.add('facility-map__tag--compact');
        });
        const iconos = etiquetas.map(function (etiqueta) {
            return etiqueta.getBoundingClientRect();
        });
        const conNombre = [];
        etiquetas.forEach(function (etiqueta, indice) {
            etiqueta.classList.remove('facility-map__tag--compact');
            const caja = etiqueta.getBoundingClientRect();
            const pisa = conNombre.some(function (otra) { return seSolapan(caja, otra); })
                || iconos.some(function (otro, otroIndice) { return otroIndice !== indice && seSolapan(caja, otro); });
            if (pisa) {
                etiqueta.classList.add('facility-map__tag--compact');
            } else {
                conNombre.push(caja);
            }
        });
    }

    function seSolapan(a, b) {
        return a.left < b.right + MARGEN_ETIQUETAS && b.left < a.right + MARGEN_ETIQUETAS
            && a.top < b.bottom + MARGEN_ETIQUETAS && b.top < a.bottom + MARGEN_ETIQUETAS;
    }

    /** Contorno de la ficha como [[lat, lng], ...], o null si no tiene o está mal formado. */
    function contornoDe(tarjeta) {
        try {
            const puntos = JSON.parse(tarjeta.dataset.outline || 'null');
            return Array.isArray(puntos) && puntos.length >= 3 ? puntos : null;
        } catch (e) {
            return null; // contorno mal formado: se usa el círculo
        }
    }

    /** Color de un estado, definido en variables.css (--map-status-ESTADO). */
    function colorDe(estado) {
        return estilos.getPropertyValue('--map-status-' + estado).trim();
    }

    function nombreDe(tarjeta) {
        return tarjeta.querySelector('.facility-card__name').textContent;
    }

    // ---------- 3. Encuadre ----------

    /** Ajusta el zoom a las coordenadas de las instalaciones; sin ninguna, el mapa se queda en el club. */
    function encuadrar(puntos) {
        if (puntos.length === 0) {
            return;
        }
        // A la izquierda se deja hueco para el panel de filtros, que flota sobre el mapa
        const panel = document.querySelector('.facility-map__panel');
        const anchoPanel = panel && window.innerWidth > 720 ? panel.offsetWidth + 24 : 0;
        mapa.fitBounds(L.latLngBounds(puntos), {
            paddingTopLeft: [anchoPanel + 30, 30],
            // A la derecha, hueco para las etiquetas, que salen hacia ese lado desde el centro de cada instalación
            paddingBottomRight: [window.innerWidth > 720 ? 170 : 30, 70],
            maxZoom: 19
        });
    }

    // ---------- Diálogo ----------

    /** Abre el diálogo con la ficha de la instalación y apunta sus botones a ella. */
    function abrirDialogo(tarjeta) {
        titulo.textContent = nombreDe(tarjeta);
        detalle.replaceChildren(tarjeta.querySelector('.facility-card__body').cloneNode(true));
        detalle.className = 'map-status--' + tarjeta.dataset.status;
        // Las instalaciones que no se reservan no tienen destino: sin él, no hay botón
        reservar.href = tarjeta.dataset.bookUrl || '#';
        reservar.style.display = tarjeta.dataset.bookUrl ? '' : 'none';
        masInfo.href = tarjeta.dataset.infoUrl;
        dialogo.showModal();
    }
});
