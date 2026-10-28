document.addEventListener('DOMContentLoaded', function () {
    const instalacion = document.getElementById('facility');
    const aforo = document.getElementById('capacity');
    const ayuda = document.getElementById('capacity-help');
    if (!instalacion || !aforo || !ayuda) {
        return;
    }
    const porDefecto = ayuda.textContent;

    // Las plazas del curso no pueden superar el aforo de la instalación elegida
    function ajustarAforo() {
        const opcion = instalacion.selectedOptions[0];
        const maximo = opcion ? opcion.dataset.capacity : undefined;
        if (maximo) {
            aforo.max = maximo;
            ayuda.textContent = ayuda.dataset.template.replace('{0}', maximo);
        } else {
            aforo.removeAttribute('max');
            ayuda.textContent = porDefecto;
        }
    }

    instalacion.addEventListener('change', ajustarAforo);
    ajustarAforo();
});
