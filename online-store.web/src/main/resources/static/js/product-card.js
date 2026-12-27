// Tarjeta de producto compartida por la portada y las categorias (recibe datos ya escapados)
function formatPrice(value) {
    return Number(value).toLocaleString('en-US', { style: 'currency', currency: 'USD' });
}

function productCard(product) {
    const soldOut = product.stock <= 0;
    return `
        <a class="product-card${soldOut ? ' is-sold-out' : ''}" href="product.html?id=${product.id}">
            <div class="product-shot">
                <img src="product-images/${product.imgName}" alt="${product.productName}" loading="lazy">
                ${soldOut ? '<span class="badge-stock">Agotado</span>' : ''}
            </div>
            <div class="product-info">
                <span class="product-tag">${product.categoryName || ''}</span>
                <h3>${product.productName}</h3>
                <p>${product.description}</p>
                <span class="product-price">${formatPrice(product.price)}</span>
            </div>
        </a>`;
}
