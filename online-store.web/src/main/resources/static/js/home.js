// Secciones de productos de la portada
document.addEventListener('DOMContentLoaded', () => {
    const getJson = url => fetch(url).then(response => {
        if (!response.ok) throw new Error(url + ' ' + response.status);
        return response.json().then(escapeDeep);
    });

    // Los ultimos productos estan al final de la paginacion
    getJson('product/products?page=1').then(first => {
        const last = first.numberOfPages;
        const pages = [last, last - 1].filter(page => page > 0);
        return Promise.all(pages.map(page => getJson(`product/products?page=${page}`)));
    }).then(results => {
        const newest = results.flatMap(result => result.products.slice().reverse())
            .filter(product => product.stock > 0).slice(0, 8);
        document.getElementById('newest').innerHTML = newest.map(productCard).join('');

        const star = newest[0];
        if (star) {
            document.getElementById('hero-product').innerHTML = `
                <a class="hero-card" href="product.html?id=${star.id}">
                    <span class="hero-label">Recién llegado</span>
                    <div class="product-shot"><img src="product-images/${star.imgName}" alt="${star.productName}"></div>
                    <div class="hero-card-info">
                        <span>${star.productName}</span>
                        <strong>${formatPrice(star.price)}</strong>
                    </div>
                </a>`;
        }
    }).catch(error => console.error('Error al cargar productos:', error));

    getJson('product/category?id=1&page=1')
        .then(data => {
            document.getElementById('gaming').innerHTML =
                data.products.filter(product => product.stock > 0).slice(0, 4).map(productCard).join('');
        })
        .catch(error => console.error('Error al cargar laptops:', error));

    getJson('user/current').then(() => {
        document.getElementById('join').hidden = true;
    }).catch(() => { /* sin sesion la respuesta viene vacia */ });
});
