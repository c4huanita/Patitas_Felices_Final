

document.addEventListener('DOMContentLoaded', () => {
    document.querySelectorAll('.modal[data-auto-abrir="true"]').forEach(modal => {
        bootstrap.Modal.getOrCreateInstance(modal).show();
    });
});

document.addEventListener('change', (event) => {
    const select = event.target.closest('select[data-auto-submit="true"]');
    if (!select || !select.form) return;
    const targetId = select.dataset.resetTarget;
    if (targetId) {
        const dependent = document.getElementById(targetId);
        if (dependent) dependent.value = '';
    }
    select.form.requestSubmit();
});

document.addEventListener('change', (event) => {
    const input = event.target.closest('input[type="file"][data-preview-target]');
    if (!input) return;
    const preview = document.getElementById(input.dataset.previewTarget);
    if (!preview) return;
    const file = input.files && input.files[0];
    if (!file || !file.type.startsWith('image/')) {
        preview.removeAttribute('src');
        preview.hidden = true;
        return;
    }
    const reader = new FileReader();
    reader.onload = () => { preview.src = reader.result; preview.hidden = false; };
    reader.readAsDataURL(file);
});

document.addEventListener('click', (event) => {
    const boton = event.target.closest('[data-toggle-password]');
    if (!boton) return;
    const input = document.getElementById(boton.dataset.togglePassword);
    if (!input) return;
    const visible = input.type === 'text';
    input.type = visible ? 'password' : 'text';
    const icono = boton.querySelector('i');
    if (icono) icono.className = visible ? 'bi bi-eye' : 'bi bi-eye-slash';
    boton.setAttribute('aria-label', visible ? 'Mostrar contraseña' : 'Ocultar contraseña');
    boton.setAttribute('aria-pressed', String(!visible));
});
