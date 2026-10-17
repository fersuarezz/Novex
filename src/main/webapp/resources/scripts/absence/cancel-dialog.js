document.addEventListener('DOMContentLoaded', function () {
    const dialog = document.getElementById('cancel-dialog');
    if (!dialog) {
        return;
    }
    const form = dialog.querySelector('form');
    const summary = dialog.querySelector('[data-summary]');

    // Al pulsar la X de una solicitud se abre el dialogo apuntando a su URL de cancelar
    document.addEventListener('click', function (event) {
        const button = event.target.closest('[data-cancel-url]');
        if (!button) {
            return;
        }
        form.action = button.dataset.cancelUrl + '#my-requests';
        const title = button.closest('.request-item')?.querySelector('.request-item__title');
        summary.textContent = title ? title.textContent.replace(/\s+/g, ' ').trim() : '';
        dialog.showModal();
    });

    dialog.querySelector('[data-close-dialog]').addEventListener('click', function () {
        dialog.close();
    });

    // Clic fuera del contenido cierra el dialogo
    dialog.addEventListener('click', function (event) {
        if (event.target === dialog) {
            dialog.close();
        }
    });
});
