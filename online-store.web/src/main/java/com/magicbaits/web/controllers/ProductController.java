package com.magicbaits.web.controllers;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.magicbaits.core.facades.CategoryFacade;
import com.magicbaits.core.facades.ProductFacade;
import com.magicbaits.persistence.dao.ProductDao.DeleteResult;
import com.magicbaits.persistence.entities.Product;
import com.magicbaits.persistence.entities.impl.DefaultProduct;
import com.magicbaits.web.controllers.forms.ProductForm;
import com.magicbaits.web.controllers.forms.ProductUpdate;
import com.magicbaits.web.images.ImageStorage;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/product")
public class ProductController {

	private static final Logger LOG = LoggerFactory.getLogger(ProductController.class);
	private static final int PAGINATION_LIMIT = 6;

	private final ProductFacade productFacade;
	private final CategoryFacade categoryFacade;
	private final ImageStorage images;

	public ProductController(ProductFacade productFacade, CategoryFacade categoryFacade, ImageStorage images) {
		this.productFacade = productFacade;
		this.categoryFacade = categoryFacade;
		this.images = images;
	}

	@GetMapping
	public Product getProduct(@RequestParam int id) {
		Product product = productFacade.getProductById(id);
		if (product.getProductName() == null) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado");
		}
		return product;
	}

	@GetMapping("/search")
	public List<Product> getProductsLikeSearch(@RequestParam String query) {
		return productFacade.getProductsLikeName(query);
	}

	@GetMapping("/products")
	public Map<String, Object> getProductsByPage(@RequestParam int page) {
		return Map.of("products", productFacade.getProductsForPageWithLimit(page, PAGINATION_LIMIT),
				"numberOfPages", productFacade.getNumberOfPagesForAllProducts(PAGINATION_LIMIT));
	}

	@GetMapping("/category")
	public Map<String, Object> getProductsByCategory(@RequestParam int id, @RequestParam int page) {
		return Map.of("products", productFacade.getProductsByCategoryIdForPageWithLimit(id, page, PAGINATION_LIMIT),
				"numberOfPages", productFacade.getNumberOfPagesForCategory(id, PAGINATION_LIMIT));
	}

	@PostMapping("/add")
	public String addProduct(@Valid ProductForm form, @RequestParam MultipartFile productImage) throws IOException {
		if (categoryFacade.getCategories().stream().noneMatch(c -> c.getId().equals(form.category()))) {
			throw new IllegalArgumentException("La categoria no existe");
		}
		Product product = new DefaultProduct();
		product.setProductName(form.productName());
		product.setPrice(form.price());
		product.setDescription(form.description());
		product.setStock(form.productStock());
		product.setImgName(images.store(productImage));
		try {
			productFacade.addProduct(product, form.category());
		} catch (RuntimeException e) {
			images.delete(product.getImgName()); // no dejar imagenes sin producto
			throw e;
		}
		LOG.info("Producto agregado: {}", product.getProductName());
		return "Producto agregado con éxito";
	}

	@PutMapping("/update")
	public String updateProduct(@Valid @RequestBody ProductUpdate form) {
		Product product = new DefaultProduct();
		product.setId(form.id());
		product.setProductName(form.productName());
		product.setPrice(form.price());
		product.setDescription(form.description());
		product.setCategoryName(form.categoryName());
		product.setStock(form.stock());
		if (!productFacade.updateProduct(product)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Error al actualizar el producto");
		}
		return "Producto actualizado con éxito";
	}

	@DeleteMapping("/delete")
	public String deleteProduct(@RequestParam int id) {
		String imageName = productFacade.getProductById(id).getImgName();
		DeleteResult result = productFacade.deleteProduct(id);
		if (result == DeleteResult.NOT_FOUND) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Error al eliminar el producto");
		}
		// Un producto vendido se oculta y conserva su imagen para el historial
		if (result == DeleteResult.DELETED && imageName != null && !productFacade.isImageInUse(imageName)) {
			images.delete(imageName);
		}
		LOG.info("Producto {} eliminado ({})", id, result);
		return "Producto eliminado con exito";
	}
}
