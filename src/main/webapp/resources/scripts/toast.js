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
    const anteriores = document.querySelectorAll('.toast');
    if (anteriores.length > 0) {
        const ultimo = anteriores[anteriores.length - 1].getBoundingClientRect();
        toast.style.top = (ultimo.bottom + 16) + 'px';
    }
    document.body.appendChild(toast);
    ocultarToast(toast);
}

document.addEventListener('DOMContentLoaded', function () {
    document.querySelectorAll('.toast').forEach(ocultarToast);
});
