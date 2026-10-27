document.addEventListener('DOMContentLoaded', function () {
    const boton = document.querySelector('[data-availability-now]');
    if (!boton) {
        return;
    }
    const form = boton.closest('form');

    function dosDigitos(n) {
        return String(n).padStart(2, '0');
    }

    // "Ahora" rellena fecha y hora locales y lanza la consulta
    boton.addEventListener('click', function () {
        const ahora = new Date();
        form.elements['date'].value = ahora.getFullYear() + '-' + dosDigitos(ahora.getMonth() + 1) + '-' + dosDigitos(ahora.getDate());
        form.elements['time'].value = dosDigitos(ahora.getHours()) + ':' + dosDigitos(ahora.getMinutes());
        form.requestSubmit();
    });
});

// El detalle del empleado se muestra en un modal: se pide la página de detalle y se reutiliza su tarjeta.
// Sin JS (o si algo falla) el enlace sigue llevando a la página de detalle.
document.addEventListener('click', async function (event) {
    const enlace = event.target.closest('[data-employee-detail]');
    if (!enlace || event.button !== 0 || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) {
        return;
    }
    event.preventDefault();
    try {
        const response = await fetch(enlace.href, { headers: { 'Accept': 'text/html' } });
        if (!response.ok) {
            throw new Error(response.status);
        }
        const doc = new DOMParser().parseFromString(await response.text(), 'text/html');
        const detalle = doc.querySelector('.detail-card');
        if (!detalle) {
            throw new Error('sin detalle');
        }
        const cuerpo = document.querySelector('[data-employee-detail-body]');
        cuerpo.replaceChildren(...Array.from(detalle.childNodes).map(function (nodo) {
            return document.importNode(nodo, true);
        }));
        abrirModal('employee-detail-modal');
    } catch (e) {
        window.location.href = enlace.href;
    }
});
