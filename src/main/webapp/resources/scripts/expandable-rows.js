document.addEventListener('click', function (event) {
    const button = event.target.closest('[data-toggle-row]');
    if (!button) {
        return;
    }
    const detail = document.getElementById(button.getAttribute('aria-controls'));
    if (!detail) {
        return;
    }
    const expanded = button.getAttribute('aria-expanded') === 'true';
    // Si el boton pertenece a un grupo, al abrirlo se cierran los demas del grupo
    const group = button.dataset.toggleGroup;
    if (group && !expanded) {
        document.querySelectorAll('[data-toggle-group="' + group + '"]').forEach(function (other) {
            if (other !== button && other.getAttribute('aria-expanded') === 'true') {
                other.setAttribute('aria-expanded', 'false');
                document.getElementById(other.getAttribute('aria-controls')).hidden = true;
            }
        });
    }
    button.setAttribute('aria-expanded', String(!expanded));
    detail.hidden = expanded;
    button.closest('tr').classList.toggle('is-open', !expanded);
});
