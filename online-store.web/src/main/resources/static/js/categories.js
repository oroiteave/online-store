function displayCategories(categories) {
    document.getElementById('categories').innerHTML = categories.map(category => `
        <a class="category-tile" href="category.html?id=${category.id}">
            <div class="product-shot"><img src="product-images/${category.imgName}" alt="${category.categoryName}"></div>
            <span>${category.categoryName} <i aria-hidden="true">→</i></span>
        </a>`).join('');
}

document.addEventListener('DOMContentLoaded', () => {
    fetch('category')
        .then(response => response.json().then(escapeDeep))
        .then(displayCategories)
        .catch(error => console.error('Error al obtener las categorías:', error));
});
