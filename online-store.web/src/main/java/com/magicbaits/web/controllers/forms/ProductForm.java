package com.magicbaits.web.controllers.forms;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ProductForm(
		@NotBlank(message = "El nombre es obligatorio") @Size(max = 45) String productName,
		@NotNull @DecimalMin(value = "0.01", message = "El precio debe ser mayor que 0") @Digits(integer = 13, fraction = 2) BigDecimal price,
		@NotBlank(message = "La descripcion es obligatoria") @Size(max = 1500) String description,
		@NotNull Integer category,
		@NotNull @Min(value = 0, message = "El stock no puede ser negativo") Integer productStock) {
}
