/*
 * Mapa de instalaciones (Leaflet).
 *
 * Los datos salen de las fichas ocultas de map.jsp (<article class="facility-card">, atributos data-*),
 * así que el mapa muestra exactamente las instalaciones que ha devuelto el servidor, con los filtros ya aplicados.
 *
 *   1. crearMapa: mapa base de OpenStreetMap centrado en el club.
 *   2. dibujarInstalacion, por cada ficha con coordenadas: su contorno (o un círculo si no lo tiene)
 *      del color de su estado, y un borde azul discontinuo si el usuario tiene una reserva más tarde.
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
    document.querySelectorAll('.facility-card[data-lat]').forEach(function (tarjeta) {
        posiciones.push(...dibujarInstalacion(tarjeta));
    });
    encuadrar(posiciones);

    // ---------- 1. Mapa base ----------

    function crearMapa() {
        // Leaflet necesita una vista antes de añadir capas; encuadrar() la ajusta después
        const nuevo = L.map(contenedor, { scrollWheelZoom: false, zoomControl: false, maxZoom: 19 })
            .setView(CENTRO_CLUB, 18);
        L.control.zoom({ position: 'bottomright' }).addTo(nuevo);
        // Capas propias para que el orden no dependa de qué instalación se dibuje antes (las zonas van en la 400):
        // los halos, debajo de todas las zonas, y el borde de "tu reserva más tarde", encima
        nuevo.createPane('halos').style.zIndex = 350;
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

        // Halo blanco bajo el borde: separa la zona del mapa sea cual sea su color
        forma({ pane: 'halos', color: '#ffffff', weight: 8, opacity: .95, fill: false, interactive: false }).addTo(mapa);

        forma({ color: color, weight: 3, opacity: 1, fillColor: color, fillOpacity: .7 })
            .bindTooltip(nombreDe(tarjeta), { direction: 'top' })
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
        return contorno || [centro];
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
            paddingBottomRight: [30, 70],
            maxZoom: 19
        });
    }

    // ---------- Diálogo ----------

    /** Abre el diálogo con la ficha de la instalación y apunta sus botones a ella. */
    function abrirDialogo(tarjeta) {
        titulo.textContent = nombreDe(tarjeta);
        detalle.replaceChildren(tarjeta.querySelector('.facility-card__body').cloneNode(true));
        detalle.className = 'map-status--' + tarjeta.dataset.status;
        reservar.href = tarjeta.dataset.bookUrl;
        masInfo.href = tarjeta.dataset.infoUrl;
        dialogo.showModal();
    }
});
