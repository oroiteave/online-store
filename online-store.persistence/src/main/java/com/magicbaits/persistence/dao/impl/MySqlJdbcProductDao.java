package com.magicbaits.persistence.dao.impl;

import static com.magicbaits.persistence.dao.impl.RowMappers.PRODUCT;
import static com.magicbaits.persistence.dao.impl.RowMappers.PRODUCT_COLUMNS;
import static com.magicbaits.persistence.dao.impl.RowMappers.PRODUCT_JOINS;

import java.sql.Statement;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.magicbaits.persistence.dao.ProductDao;
import com.magicbaits.persistence.dto.ProductDto;

@Repository
public class MySqlJdbcProductDao implements ProductDao {

	private static final String SELECT = "SELECT " + PRODUCT_COLUMNS + " FROM product pr " + PRODUCT_JOINS
			+ " WHERE pr.active";

	private final JdbcTemplate jdbc;

	public MySqlJdbcProductDao(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	@Transactional
	public boolean saveProduct(ProductDto product, int categoryId) {
		GeneratedKeyHolder key = new GeneratedKeyHolder();
		jdbc.update(connection -> {
			var ps = connection.prepareStatement(
					"INSERT INTO product (product_name, price, category_id, image_name, description) VALUES (?,?,?,?,?)",
					Statement.RETURN_GENERATED_KEYS);
			ps.setString(1, product.getProductName());
			ps.setBigDecimal(2, product.getPrice());
			ps.setInt(3, categoryId);
			ps.setString(4, product.getImgName());
			ps.setString(5, product.getDescription());
			return ps;
		}, key);
		jdbc.update("INSERT INTO inventory (product_id, stock) VALUES (?, ?)", key.getKey().intValue(),
				product.getStock());
		return true;
	}

	@Override
	public ProductDto getProductByProductId(int id) {
		return jdbc.query(SELECT + " AND pr.id = ?", PRODUCT, id).stream().findFirst().orElse(null);
	}

	@Override
	public List<ProductDto> getProductsLikeName(String searchQuery) {
		return jdbc.query(SELECT + " AND UPPER(pr.product_name) LIKE UPPER(CONCAT('%',?,'%')) ORDER BY pr.id",
				PRODUCT, searchQuery);
	}

	@Override
	public List<ProductDto> getProductsByCategoryIdPaginationLimit(int categoryId, int page, int paginationLimit) {
		return jdbc.query(SELECT + " AND pr.category_id = ? ORDER BY pr.id LIMIT ?, ?", PRODUCT, categoryId,
				RowMappers.offset(page, paginationLimit), paginationLimit);
	}

	@Override
	public List<ProductDto> getProductsByPaginationLimit(int page, int paginationLimit) {
		return jdbc.query(SELECT + " ORDER BY pr.id LIMIT ?, ?", PRODUCT,
				RowMappers.offset(page, paginationLimit), paginationLimit);
	}

	@Override
	public int getProductCountForCategory(int categoryId) {
		return jdbc.queryForObject("SELECT COUNT(*) FROM product WHERE active AND category_id = ?", Integer.class,
				categoryId);
	}

	@Override
	public int getProductCount() {
		return jdbc.queryForObject("SELECT COUNT(*) FROM product WHERE active", Integer.class);
	}

	@Override
	@Transactional
	public boolean updateProduct(ProductDto product) {
		int rows = jdbc.update("UPDATE product SET product_name = ?, price = ?, description = ?, "
				+ "category_id = COALESCE((SELECT id FROM category WHERE category_name = ?), category_id) "
				+ "WHERE id = ? AND active", product.getProductName(), product.getPrice(), product.getDescription(),
				product.getCategoryDto().getCategoryName(), product.getId());
		if (rows == 0) {
			return false;
		}
		jdbc.update("UPDATE inventory SET stock = ? WHERE product_id = ?", product.getStock(), product.getId());
		return true;
	}

	@Override
	@Transactional
	public DeleteResult deleteProduct(int productId) {
		if (getProductByProductId(productId) == null) {
			return DeleteResult.NOT_FOUND;
		}
		int sold = jdbc.queryForObject("SELECT COUNT(*) FROM purchase_product WHERE product_id = ?", Integer.class,
				productId);
		if (sold > 0) {
			jdbc.update("UPDATE product SET active = FALSE WHERE id = ?", productId);
			return DeleteResult.ARCHIVED;
		}
		jdbc.update("DELETE FROM inventory WHERE product_id = ?", productId);
		jdbc.update("DELETE FROM product WHERE id = ?", productId);
		return DeleteResult.DELETED;
	}

	@Override
	public boolean isImageInUse(String imageName) {
		return jdbc.queryForObject("SELECT COUNT(*) FROM product WHERE image_name = ?", Integer.class, imageName) > 0;
	}

	@Override
	public boolean decrementStock(int productId) {
		return jdbc.update("UPDATE inventory i JOIN product pr ON pr.id = i.product_id SET i.stock = i.stock - 1 "
				+ "WHERE i.product_id = ? AND i.stock > 0 AND pr.active", productId) > 0;
	}
}
