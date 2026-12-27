package com.magicbaits.core.facades;

import java.util.List;

import com.magicbaits.persistence.entities.Category;

public interface CategoryFacade {
	List<Category> getCategories();
	Category getCategoryById(int id);
}
