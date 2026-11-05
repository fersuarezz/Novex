// Reservar una instalación
document.addEventListener('DOMContentLoaded', function () {
    // Al elegir una hora, el panel de la reserva muestra la franja sin esperar a enviar
    const resumen = document.querySelector('[data-summary-time]');
    if (resumen) {
        document.querySelectorAll('.booking-slot input[name="time"]').forEach(function (radio) {
            radio.addEventListener('change', function () {
                resumen.textContent = radio.value + ' – ' + radio.dataset.end;
            });
        });
    }
});
