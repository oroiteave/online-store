package com.magicbaits.persistence.entities;

import java.math.BigDecimal;

public interface Product{
	int getId();
	String getProductName();
	String getCategoryName();
	BigDecimal getPrice();
	String getImgName();
	String getDescription();
	int getStock();
	
	void setImgName(String imgName);
	void setDescription(String description);
	void setId(int id);
	void setProductName(String newProductName);
	void setCategoryName(String newCategoryName);
	void setPrice(BigDecimal price);
	void setStock(int stock);
}
