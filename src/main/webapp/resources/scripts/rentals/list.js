// Revisión de la fianza: el mismo diálogo para todos los alquileres, con los datos del elegido
document.addEventListener('DOMContentLoaded', function () {
    const modal = document.getElementById('deposit-modal');
    if (!modal) {
        return;
    }
    const formulario = modal.querySelector('form');
    const intro = modal.querySelector('[data-deposit-intro]');
    const devuelto = modal.querySelector('[data-deposit-returned]');
    const euros = new Intl.NumberFormat(document.documentElement.lang || 'es', {style: 'currency', currency: 'EUR'});

    document.querySelectorAll('[data-deposit-open]').forEach(function (boton) {
        boton.addEventListener('click', function () {
            const fianza = parseFloat(boton.dataset.deposit);
            formulario.action = boton.dataset.action;
            intro.textContent = intro.dataset.template
                .replace('{0}', boton.dataset.company)
                .replace('{1}', euros.format(fianza));
            devuelto.value = boton.dataset.deposit;
            devuelto.max = boton.dataset.deposit;
            modal.showModal();
            devuelto.focus();
        });
    });
});
