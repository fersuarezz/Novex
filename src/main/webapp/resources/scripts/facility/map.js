/*
 * Mapa de instalaciones: dibuja cada instalación con su contorno real (data-outline), sombreado
 * del color de su estado. Si una instalación no tiene contorno se dibuja un círculo en su centro.
 * Los datos salen de las tarjetas del listado (atributos data-*), así que el mapa siempre
 * muestra lo mismo que la lista, con los filtros ya aplicados.
 * Al pulsar una zona se abre el diálogo #facility-modal con la tarjeta de la instalación.
 */
document.addEventListener('DOMContentLoaded', function () {
    const contenedor = document.getElementById('facility-map');
    if (!contenedor || typeof L === 'undefined') {
        return;
    }

    const RADIO_ZONA_METROS = 45;
    const estilos = getComputedStyle(contenedor);

    function colorDe(estado) {
        return estilos.getPropertyValue('--map-status-' + estado).trim();
    }

    // Vista inicial en el recinto del club (Grupo Covadonga, Gijón): Leaflet necesita una vista
    // antes de añadir capas; luego se ajusta a las instalaciones que haya
    const CENTRO_CLUB = [43.5322, -5.6390];
    const mapa = L.map(contenedor, { scrollWheelZoom: false, zoomControl: false, maxZoom: 19 })
        .setView(CENTRO_CLUB, 18);
    L.control.zoom({ position: 'bottomright' }).addTo(mapa);
    // Mapa base de OpenStreetMap (no necesita clave de API)
    L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
        maxZoom: 19,
        attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
    }).addTo(mapa);

    // La rueda del ratón solo hace zoom después de pulsar en el mapa, para no atrapar el scroll de la página
    mapa.on('click', function () { mapa.scrollWheelZoom.enable(); });
    mapa.on('mouseout', function () { mapa.scrollWheelZoom.disable(); });

    const dialogo = document.getElementById('facility-modal');
    const titulo = dialogo.querySelector('.modal__title');
    const detalle = dialogo.querySelector('[data-facility-detail]');
    const reservar = dialogo.querySelector('[data-facility-book]');

    function abrirDialogo(tarjeta) {
        titulo.textContent = tarjeta.querySelector('.facility-card__name').textContent;
        detalle.replaceChildren(tarjeta.querySelector('.facility-card__body').cloneNode(true));
        detalle.style.setProperty('--status-color', colorDe(tarjeta.dataset.status));
        reservar.href = tarjeta.dataset.bookUrl;
        dialogo.showModal();
    }

    function contornoDe(tarjeta) {
        try {
            const puntos = JSON.parse(tarjeta.dataset.outline || 'null');
            return Array.isArray(puntos) && puntos.length >= 3 ? puntos : null;
        } catch (e) {
            return null; // contorno mal formado: se usa el círculo
        }
    }

    const posiciones = [];
    document.querySelectorAll('.facility-card[data-lat]').forEach(function (tarjeta) {
        const posicion = [parseFloat(tarjeta.dataset.lat), parseFloat(tarjeta.dataset.lng)];
        const contorno = contornoDe(tarjeta);
        const color = colorDe(tarjeta.dataset.status);
        const reservada = tarjeta.dataset.reserved === 'true';
        const estilo = { color: color, weight: 3, opacity: 1, fillColor: color, fillOpacity: .7 };
        // Halo blanco bajo el borde: separa la zona del mapa sea cual sea su color
        const halo = { color: '#ffffff', weight: 8, opacity: .95, fill: false, interactive: false };

        function forma(opciones) {
            return contorno
                ? L.polygon(contorno, opciones)
                : L.circle(posicion, Object.assign({ radius: RADIO_ZONA_METROS }, opciones));
        }

        forma(halo).addTo(mapa);
        const zona = forma(estilo).addTo(mapa);
        posiciones.push.apply(posiciones, contorno || [posicion]);
        zona.bindTooltip(tarjeta.querySelector('.facility-card__name').textContent, { direction: 'top' });
        zona.on('click', function (event) {
            L.DomEvent.stopPropagation(event);
            abrirDialogo(tarjeta);
        });

        // Las instalaciones reservadas llevan además un marcador con el icono de reserva
        if (reservada) {
            L.marker(posicion, {
                icon: L.divIcon({
                    className: 'facility-map__pin',
                    html: '<i class="fa-solid fa-bookmark" aria-hidden="true"></i>',
                    iconSize: [28, 28],
                    iconAnchor: [14, 14]
                }),
                keyboard: false
            }).on('click', function () { abrirDialogo(tarjeta); }).addTo(mapa);
        }
    });

    // Encuadre a partir de las coordenadas (no de las capas); si no hay ninguna, se queda en el club
    if (posiciones.length > 0) {
        // A la izquierda se deja hueco para el panel de filtros, que flota sobre el mapa
        const panel = document.querySelector('.facility-map__panel');
        const anchoPanel = panel && window.innerWidth > 720 ? panel.offsetWidth + 24 : 0;
        mapa.fitBounds(L.latLngBounds(posiciones), {
            paddingTopLeft: [anchoPanel + 30, 30],
            paddingBottomRight: [30, 70],
            maxZoom: 19
        });
    }
});
