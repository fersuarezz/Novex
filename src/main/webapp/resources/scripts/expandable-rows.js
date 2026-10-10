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
    button.setAttribute('aria-expanded', String(!expanded));
    detail.hidden = expanded;
    button.closest('tr').classList.toggle('is-open', !expanded);
});
