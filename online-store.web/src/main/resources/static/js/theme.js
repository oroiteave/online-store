// Tema oscuro/claro. Se carga en <head> para que la pagina no parpadee.
(function () {
    const root = document.documentElement;
    let saved = null;
    try { saved = localStorage.getItem('theme'); } catch (e) { /* almacenamiento bloqueado */ }
    root.dataset.theme = saved === 'light' ? 'light' : 'dark';

    // La cabecera se inserta despues, por eso los eventos se delegan en document
    document.addEventListener('click', event => {
        if (event.target.closest('#theme-toggle')) {
            root.dataset.theme = root.dataset.theme === 'dark' ? 'light' : 'dark';
            try { localStorage.setItem('theme', root.dataset.theme); } catch (e) { /* sin guardar */ }
        }
        const toggler = event.target.closest('#menu-toggle');
        if (toggler) {
            const open = document.getElementById('navbarNav').classList.toggle('show');
            toggler.setAttribute('aria-expanded', open);
        }
    });

    // Enter en el buscador abre la primera sugerencia
    document.addEventListener('submit', event => {
        if (event.target.id === 'searchForm') {
            event.preventDefault();
            const first = document.querySelector('#suggestions a');
            if (first) location.href = first.href;
        }
    });
})();
