// Envia el token CSRF (cookie XSRF-TOKEN) en cada peticion que modifica datos
(function () {
    function token() {
        const match = document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]*)/);
        return match ? decodeURIComponent(match[1]) : '';
    }

    const originalFetch = window.fetch;
    window.fetch = function (url, options = {}) {
        const method = (options.method || 'GET').toUpperCase();
        const sameOrigin = new URL(url, document.baseURI).origin === location.origin;
        if (method !== 'GET' && sameOrigin) {
            const headers = new Headers(options.headers);
            headers.set('X-XSRF-TOKEN', token());
            options = { ...options, headers };
        }
        return originalFetch(url, options);
    };

    document.addEventListener('submit', function (event) {
        const form = event.target;
        if (form.method !== 'post') return;
        let input = form.querySelector('input[name="_csrf"]');
        if (!input) {
            input = document.createElement('input');
            input.type = 'hidden';
            input.name = '_csrf';
            form.appendChild(input);
        }
        input.value = token();
    }, true);
})();
