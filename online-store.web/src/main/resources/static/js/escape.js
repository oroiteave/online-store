// Escapa los textos recibidos del servidor para poder insertarlos con innerHTML
function escapeDeep(value) {
    if (typeof value === 'string') {
        return value.replace(/[&<>"']/g, c => ({'&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'}[c]));
    }
    if (Array.isArray(value)) {
        return value.map(escapeDeep);
    }
    if (value && typeof value === 'object') {
        return Object.fromEntries(Object.entries(value).map(([k, v]) => [k, escapeDeep(v)]));
    }
    return value;
}
