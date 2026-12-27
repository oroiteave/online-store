package com.magicbaits.web.controllers.forms;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SignUpForm(
		@NotBlank(message = "El nombre es obligatorio") @Size(max = 45, message = "Nombre demasiado largo") String firstName,
		@NotBlank(message = "El apellido es obligatorio") @Size(max = 45, message = "Apellido demasiado largo") String lastName,
		@NotBlank(message = "El email es obligatorio") @Email(message = "Email no valido") @Size(max = 50, message = "Email demasiado largo") String email,
		@NotNull String password,
		@NotNull String confirmPassword) {
}
