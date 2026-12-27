package com.magicbaits.core.facades;

import com.magicbaits.persistence.dao.ProductDao.DeleteResult;
import java.util.List;

import com.magicbaits.persistence.entities.Product;

public interface ProductFacade {
	
	boolean addProduct(Product product,int categoryId);
	
	boolean updateProduct(Product product);
	
	List<Product> getProductsLikeName(String searchQuery);


	List<Product> getProductsByCategoryIdForPageWithLimit(int categoryId, int page, int paginationLimit);

	int getNumberOfPagesForCategory(int categoryId, int paginationLimit);

	
	int getNumberOfPagesForAllProducts(int paginationLimit);


	Product getProductById(int parameter);
	
	List<Product> getProductsForPageWithLimit(int page, int paginationLimit);
	
	DeleteResult deleteProduct(int productId);

	boolean isImageInUse(String imageName);
	
	boolean decrementStock(int productId);
}
