package com.magicbaits.web.controllers;

import static com.magicbaits.web.filters.PartnerCodeFilter.PARTNER_CODE_COOKIE_NAME;

import java.io.IOException;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.magicbaits.core.facades.UserFacade;
import com.magicbaits.persistence.entities.User;
import com.magicbaits.persistence.entities.impl.DefaultUser;
import com.magicbaits.web.controllers.forms.SignUpForm;
import com.magicbaits.web.security.AppUserDetails;
import com.magicbaits.web.utils.RelativeUrl;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/user")
public class UserController {

	private static final String SPECIAL_CHARACTERS = ".*[.,!@#$%^&*()_+=|<>?{}\\[\\]~-].*";

	private final UserFacade userFacade;
	private final PasswordEncoder passwordEncoder;

	public UserController(UserFacade userFacade, PasswordEncoder passwordEncoder) {
		this.userFacade = userFacade;
		this.passwordEncoder = passwordEncoder;
	}

	@GetMapping("/current")
	public User getCurrentUser(@AuthenticationPrincipal AppUserDetails principal) {
		return principal == null ? null : userFacade.getUserByid(principal.id());
	}

	@GetMapping
	public User getUserById(@RequestParam int id) {
		return userFacade.getUserByid(id);
	}

	@PutMapping
	public String updateUser(@AuthenticationPrincipal AppUserDetails principal, @RequestParam String firstName,
			@RequestParam String lastName) {
		if (firstName.isBlank() || lastName.isBlank() || firstName.length() > 45 || lastName.length() > 45) {
			throw new IllegalArgumentException("Nombre y apellido son obligatorios (maximo 45 caracteres)");
		}
		User user = userFacade.getUserByid(principal.id());
		user.setFirstName(firstName);
		user.setLastName(lastName);
		userFacade.updateUser(user);
		return "Datos de usuario actualizados correctamente";
	}

	@PutMapping("/password")
	public String updatePassword(@AuthenticationPrincipal AppUserDetails principal, @RequestParam String password,
			@RequestParam String newPassword) {
		User user = userFacade.getUserByid(principal.id());
		if (!passwordEncoder.matches(password, user.getPassword())) {
			throw new IllegalArgumentException("La contraseña actual es incorrecta");
		}
		if (!isStrong(newPassword)) {
			throw new IllegalArgumentException(passwordRule());
		}
		user.setPassword(passwordEncoder.encode(newPassword));
		userFacade.updateUser(user);
		return "Contraseña cambiada con exito";
	}

	@PutMapping("/email")
	public String updateEmail(@AuthenticationPrincipal AppUserDetails principal, @RequestParam String email) {
		User user = userFacade.getUserByid(principal.id());
		if (!email.matches("[^@\\s]+@[^@\\s]+") || email.length() > 50) {
			throw new IllegalArgumentException("Email no valido");
		}
		if (user.getEmail().equals(email)) {
			throw new IllegalArgumentException("El email no puede ser igual al anterior");
		}
		User owner = userFacade.getUserByEmail(email);
		if (owner != null && owner.getId() != user.getId()) {
			throw new IllegalArgumentException("El email ya esta registrado por otro usuario");
		}
		user.setEmail(email);
		userFacade.updateUser(user);
		return "Email cambiado con exito";
	}

	@PostMapping
	public void signUp(@Valid SignUpForm form, BindingResult binding,
			@CookieValue(name = PARTNER_CODE_COOKIE_NAME, required = false) String partnerCode,
			HttpServletResponse response, HttpSession session) throws IOException {
		String error = binding.hasErrors() ? binding.getAllErrors().get(0).getDefaultMessage() : validate(form);
		if (error != null) {
			session.setAttribute("errorMessage", error);
			response.sendRedirect(RelativeUrl.to("/user", "sign-up.html"));
			return;
		}
		User user = new DefaultUser();
		user.setFirstName(form.firstName());
		user.setLastName(form.lastName());
		user.setEmail(form.email());
		user.setPassword(passwordEncoder.encode(form.password()));
		userFacade.registerUser(user, partnerCode);
		response.sendRedirect(RelativeUrl.to("/user", "sign-in.html"));
	}

	private String validate(SignUpForm form) {
		if (!isStrong(form.password())) {
			return passwordRule();
		}
		if (!form.password().equals(form.confirmPassword())) {
			return "La contraseña de confirmación no coincide, por favor intente de nuevo.";
		}
		if (userFacade.getUserByEmail(form.email()) != null) {
			return "El email ya está registrado, por favor intenta con otro email.";
		}
		return null;
	}

	private static boolean isStrong(String password) {
		return password.length() >= 8 && password.length() <= 44 && password.matches(SPECIAL_CHARACTERS);
	}

	private static String passwordRule() {
		return "La contraseña debe tener entre 8 y 44 caracteres, y debe incluir al menos un carácter especial.";
	}
}
