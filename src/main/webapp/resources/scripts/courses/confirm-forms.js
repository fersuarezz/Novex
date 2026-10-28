// Los formularios con data-confirm-msg piden confirmación antes de enviarse
document.addEventListener('submit', async function (event) {
    const formulario = event.target.closest('form[data-confirm-msg]');
    if (!formulario || formulario.dataset.confirmed) {
        return;
    }
    event.preventDefault();
    if (await confirmar(formulario.dataset.confirmMsg)) {
        formulario.dataset.confirmed = 'true';
        formulario.submit();
    }
});
