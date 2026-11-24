// Revisión de la fianza: el mismo diálogo para todos los alquileres, con los datos del elegido
document.addEventListener('DOMContentLoaded', function () {
    const modal = document.getElementById('deposit-modal');
    if (!modal) {
        return;
    }
    const formulario = modal.querySelector('form');
    const intro = modal.querySelector('[data-deposit-intro]');
    const descuento = modal.querySelector('[data-deposit-deduction]');
    const descontar = modal.querySelector('[data-deposit-deduct]');
    const euros = new Intl.NumberFormat(document.documentElement.lang || 'es', {style: 'currency', currency: 'EUR'});

    document.querySelectorAll('[data-deposit-open]').forEach(function (boton) {
        boton.addEventListener('click', function () {
            const fianza = parseFloat(boton.dataset.deposit);
            formulario.action = boton.dataset.action;
            intro.textContent = intro.dataset.template
                .replace('{0}', boton.dataset.company)
                .replace('{1}', euros.format(fianza));
            descuento.value = '';
            descuento.max = boton.dataset.deposit;
            modal.showModal();
            descuento.focus();
        });
    });

    // Descontar exige el importe; el visto bueno no lo necesita (formnovalidate)
    descontar.addEventListener('click', function () {
        descuento.required = true;
    });
    modal.addEventListener('close', function () {
        descuento.required = false;
    });
});
