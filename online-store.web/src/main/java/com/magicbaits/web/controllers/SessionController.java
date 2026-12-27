package com.magicbaits.web.controllers;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpSession;

/** El login y el logout los gestiona Spring Security (ver SecurityConfig). */
@RestController
public class SessionController {

	@GetMapping("/session/errorMessage")
	public String errorMessage(HttpSession session) {
		String message = (String) session.getAttribute("errorMessage");
		session.removeAttribute("errorMessage"); // se muestra una sola vez
		return message;
	}
}
