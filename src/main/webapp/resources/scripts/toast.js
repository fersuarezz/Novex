function ocultarToast(toast) {
    setTimeout(function () {
        toast.classList.add('hide');
        toast.addEventListener('animationend', function () {
            toast.remove();
        });
    }, 3000);
}

function mostrarToast(tipo, mensaje) {
    const toast = document.createElement('div');
    toast.className = 'alert ' + tipo + ' toast';
    toast.textContent = mensaje;
    document.body.appendChild(toast);
    ocultarToast(toast);
}

function mostrarToastTrasRecarga(tipo, mensaje) {
    sessionStorage.setItem('toast', JSON.stringify({ tipo: tipo, mensaje: mensaje }));
}

document.addEventListener('DOMContentLoaded', function () {
    document.querySelectorAll('.toast').forEach(ocultarToast);

    const guardado = sessionStorage.getItem('toast');
    if (guardado) {
        sessionStorage.removeItem('toast');
        const toast = JSON.parse(guardado);
        mostrarToast(toast.tipo, toast.mensaje);
    }
});
