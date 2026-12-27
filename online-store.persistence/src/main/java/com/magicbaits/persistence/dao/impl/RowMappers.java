package com.magicbaits.persistence.dao.impl;

import org.springframework.jdbc.core.RowMapper;

import com.magicbaits.persistence.dto.CategoryDto;
import com.magicbaits.persistence.dto.ProductDto;

/** Consultas y mapeos compartidos entre los DAO. */
final class RowMappers {

	/** Un producto con su categoria y su stock en una sola consulta. */
	static final String PRODUCT_COLUMNS = "pr.id, pr.product_name, pr.price, pr.image_name, pr.description, "
			+ "c.id AS category_id, c.category_name, c.image_name AS category_image, i.stock";

	static final String PRODUCT_JOINS = "LEFT JOIN category c ON c.id = pr.category_id "
			+ "LEFT JOIN inventory i ON i.product_id = pr.id";

	static final RowMapper<ProductDto> PRODUCT = (rs, row) -> {
		ProductDto product = new ProductDto();
		product.setId(rs.getInt("id"));
		product.setProductName(rs.getString("product_name"));
		product.setPrice(rs.getBigDecimal("price"));
		product.setImgName(rs.getString("image_name"));
		product.setDescription(rs.getString("description"));
		product.setStock(rs.getInt("stock"));
		int categoryId = rs.getInt("category_id");
		if (!rs.wasNull()) {
			CategoryDto category = new CategoryDto();
			category.setId(categoryId);
			category.setCategoryName(rs.getString("category_name"));
			category.setImgName(rs.getString("category_image"));
			product.setCategoryDto(category);
		}
		return product;
	};

	static int offset(int page, int limit) {
		return (Math.max(1, page) - 1) * limit;
	}

	private RowMappers() {
	}
}
