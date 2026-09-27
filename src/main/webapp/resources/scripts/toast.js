document.addEventListener('DOMContentLoaded', function () {
    document.querySelectorAll('.toast').forEach(function (toast) {
        setTimeout(function () {
            toast.classList.add('hide');
            toast.addEventListener('animationend', function () {
                toast.remove();
            });
        }, 3000);
    });
});