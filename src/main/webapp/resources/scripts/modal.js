function abrirModal(id) {
    document.getElementById(id).showModal();
}

function confirmar(mensaje) {
    const modal = document.getElementById('confirm-modal');
    modal.querySelector('[data-modal-message]').textContent = mensaje;
    modal.returnValue = '';
    return new Promise(function (resolve) {
        modal.addEventListener('close', function () {
            resolve(modal.returnValue === 'accept');
        }, { once: true });
        modal.showModal();
    });
}

document.addEventListener('click', function (event) {
    if (event.target.matches('dialog.modal')) {
        event.target.close();
        return;
    }
    const abrir = event.target.closest('[data-modal-open]');
    if (abrir) {
        abrirModal(abrir.dataset.modalOpen);
        return;
    }
    const cerrar = event.target.closest('[data-modal-close]');
    if (cerrar) {
        cerrar.closest('dialog').close();
    }
});
