package com.magicbaits.persistence.dao;

import java.util.List;

import com.magicbaits.persistence.dto.ProductDto;

public interface ProductDao {

	enum DeleteResult { NOT_FOUND, DELETED, ARCHIVED }

	boolean saveProduct(ProductDto product, int categoryId);

	boolean updateProduct(ProductDto product);

	ProductDto getProductByProductId(int productId);

	List<ProductDto> getProductsLikeName(String searchQuery);

	List<ProductDto> getProductsByCategoryIdPaginationLimit(int categoryId, int page, int paginationLimit);

	List<ProductDto> getProductsByPaginationLimit(int page, int paginationLimit);

	int getProductCountForCategory(int categoryId);

	int getProductCount();

	/** Borra el producto, o solo lo oculta si aparece en alguna compra. */
	DeleteResult deleteProduct(int productId);

	boolean isImageInUse(String imageName);

	boolean decrementStock(int productId);
}
