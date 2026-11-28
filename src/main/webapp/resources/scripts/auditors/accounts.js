/* Cuentas de auditor: la ventana de alta y edición, las confirmaciones y la copia de los datos de acceso */
(function () {
    const formModal = document.getElementById('auditor-modal');
    const form = formModal.querySelector('form');
    const expiry = form.elements.expiresOn;
    const today = form.dataset.today;

    /* ---------- Alta y edición ---------- */

    /* Abre la ventana para una cuenta nueva o, con los datos de una fila, para editarla */
    function openForm(account) {
        const editing = Boolean(account);
        const values = account || {};
        form.action = editing ? values.action : form.dataset.createAction;
        ['name', 'surname', 'nif', 'email', 'expiresOn'].forEach(field => {
            form.elements[field].value = values[field] || '';
        });
        /* Al editar, una caducidad ya pasada se puede dejar como está */
        expiry.min = editing && values.expiresOn < today ? values.expiresOn : today;
        formModal.querySelectorAll('[data-create-text]').forEach(element => {
            element.textContent = editing ? element.dataset.editText : element.dataset.createText;
        });
        formModal.querySelector('[data-create-only]').hidden = editing;
        formModal.querySelector('[data-edit-only]').hidden = !editing;
        const error = formModal.querySelector('.alert');
        if (error) {
            error.remove();
        }
        formModal.showModal();
        form.elements.name.focus();
    }

    /* El mismo día dentro de unos meses o, si ese mes no lo tiene, el último */
    function monthsFromToday(months) {
        const [year, month, day] = today.split('-').map(Number);
        const date = new Date(Date.UTC(year, month - 1 + months, day));
        if (date.getUTCDate() !== day) {
            date.setUTCDate(0);
        }
        return date.toISOString().slice(0, 10);
    }

    document.querySelectorAll('[data-auditor-new]').forEach(
        button => button.addEventListener('click', () => openForm(null)));
    document.querySelectorAll('[data-auditor-edit]').forEach(
        button => button.addEventListener('click', () => openForm(button.dataset)));
    form.querySelectorAll('[data-months]').forEach(button => button.addEventListener('click', () => {
        expiry.value = monthsFromToday(Number(button.dataset.months));
    }));

    /* ---------- Confirmaciones ---------- */

    const confirmModal = document.getElementById('confirm-modal');
    document.querySelectorAll('form[data-confirm]').forEach(action => action.addEventListener('submit', async event => {
        event.preventDefault();
        confirmModal.querySelector('.modal__title').textContent = action.dataset.confirmTitle;
        const accept = confirmModal.querySelector('[data-accept]');
        accept.textContent = action.dataset.confirmAccept;
        const destructive = action.hasAttribute('data-destructive');
        accept.classList.toggle('btn-danger', destructive);
        accept.classList.toggle('btn-primary', !destructive);
        if (await confirmar(action.dataset.confirm)) {
            action.submit();
        }
    }));

    /* ---------- Datos de acceso ---------- */

    const issued = document.getElementById('issued-modal');
    if (issued) {
        const result = issued.querySelector('[data-copy-result]');
        const link = issued.querySelector('[data-absolute-url]');
        link.textContent = new URL(link.textContent.trim(), window.location.origin).href;

        const copy = async text => {
            try {
                await navigator.clipboard.writeText(text);
                result.textContent = issued.dataset.copied;
                return true;
            } catch (e) {
                // Sin permiso o fuera de un contexto seguro: se pueden seleccionar a mano
                result.textContent = issued.dataset.copyFailed;
                return false;
            }
        };

        issued.querySelectorAll('[data-copy-one]').forEach(button => button.addEventListener('click', async () => {
            const value = button.closest('li').querySelector('[data-copy-label]');
            if (await copy(value.textContent.trim())) {
                const icon = button.querySelector('i');
                icon.className = 'fa-solid fa-check';
                setTimeout(() => icon.className = 'fa-regular fa-copy', 1500);
            }
        }));
        issued.querySelector('[data-copy-all]').addEventListener('click', () => copy(Array.from(
            issued.querySelectorAll('[data-copy-label]'),
            value => `${value.dataset.copyLabel}: ${value.textContent.trim()}`).join('\n')));
        /* La contraseña no se queda en la página una vez cerrada la ventana */
        issued.addEventListener('close', () => issued.remove());
    }

    document.querySelectorAll('dialog[data-open-on-load]').forEach(dialog => dialog.showModal());
})();
