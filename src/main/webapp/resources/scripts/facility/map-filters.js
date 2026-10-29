/*
 * Filtros del mapa: el formulario se envía solo en cuanto cambia cualquier campo.
 * Los campos vacíos ("Todos") se desactivan antes de enviar para que no aparezcan en la URL
 * y el controlador los reciba como null.
 */
document.addEventListener('DOMContentLoaded', function () {
    document.querySelectorAll('form[data-auto-submit]').forEach(function (formulario) {
        formulario.addEventListener('submit', function () {
            formulario.querySelectorAll('select, input').forEach(function (campo) {
                if (campo.value === '' && (campo.tagName === 'SELECT' || campo.checked)) {
                    campo.disabled = true;
                }
            });
        });

        formulario.addEventListener('change', function () {
            formulario.requestSubmit();
        });
    });
});
