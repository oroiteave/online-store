package com.magicbaits.web.controllers;

import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

/** Las paginas muestran el texto de la respuesta, asi que los errores tambien son texto. */
@RestControllerAdvice
public class ApiExceptionHandler {

	private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

	@ExceptionHandler(BindException.class) // incluye MethodArgumentNotValidException
	ResponseEntity<String> invalidData(BindException e) {
		String detail = e.getFieldErrors().stream()
				.map(error -> error.isBindingFailure() ? "Valor no valido en " + error.getField()
						: error.getDefaultMessage())
				.distinct().collect(Collectors.joining(". "));
		return ResponseEntity.badRequest().body("Datos no validos. " + detail);
	}

	@ExceptionHandler(IllegalArgumentException.class)
	ResponseEntity<String> badRequest(IllegalArgumentException e) {
		return ResponseEntity.badRequest().body(e.getMessage());
	}

	@ExceptionHandler(ResponseStatusException.class)
	ResponseEntity<String> status(ResponseStatusException e) {
		return ResponseEntity.status(e.getStatusCode()).body(e.getReason());
	}

	@ExceptionHandler(DataAccessException.class)
	ResponseEntity<String> database(DataAccessException e) {
		LOG.error("Error de base de datos", e);
		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error al acceder a los datos");
	}
}
