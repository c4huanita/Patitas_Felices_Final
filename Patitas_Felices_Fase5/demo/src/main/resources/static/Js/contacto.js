document.addEventListener('DOMContentLoaded', () => {
    const form = document.getElementById('contact-form');
    const message = document.getElementById('mensaje');
    const count = document.getElementById('contact-count');
    if (!form || !message) return;
    let lastSuggestion = '';
    const updateCount = () => { if (count) count.textContent = `${message.value.length}/${message.maxLength}`; };
    updateCount();
    message.addEventListener('input', updateCount);
    document.querySelectorAll('[data-contact-suggestion]').forEach(link => {
        link.addEventListener('click', event => {
            event.preventDefault();
            if (!message.value.trim() || message.value === lastSuggestion) {
                lastSuggestion = link.dataset.contactSuggestion;
                message.value = lastSuggestion;
                message.dispatchEvent(new Event('input', { bubbles: true }));
            }
            const reduceMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
            document.getElementById('escribenos').scrollIntoView({ behavior: reduceMotion ? 'auto' : 'smooth', block: 'start' });
            message.focus({ preventScroll: true });
            message.setSelectionRange(message.value.length, message.value.length);
        });
    });
    const invalid = form.querySelector('.is-invalid');
    if (invalid) invalid.focus();
});
