package com.magicbaits.persistence.dao.impl;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import com.magicbaits.persistence.dao.CategoryDao;
import com.magicbaits.persistence.dto.CategoryDto;

@Repository
public class MySqlJdbcCategoryDao implements CategoryDao {

	private static final RowMapper<CategoryDto> CATEGORY = (rs, row) -> {
		CategoryDto category = new CategoryDto();
		category.setId(rs.getInt("id"));
		category.setCategoryName(rs.getString("category_name"));
		category.setImgName(rs.getString("image_name"));
		return category;
	};

	private final JdbcTemplate jdbc;

	public MySqlJdbcCategoryDao(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	public CategoryDto getCategoryByCategoryId(int id) {
		return jdbc.query("SELECT * FROM category WHERE id = ?", CATEGORY, id).stream().findFirst().orElse(null);
	}

	@Override
	public List<CategoryDto> getCategories() {
		return jdbc.query("SELECT * FROM category ORDER BY id", CATEGORY);
	}
}
