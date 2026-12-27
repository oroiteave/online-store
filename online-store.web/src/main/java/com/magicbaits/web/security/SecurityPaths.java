package com.magicbaits.web.security;

public final class SecurityPaths {

	public static final String LOGIN = "/session/login";
	public static final String LOGOUT = "/session/logout";

	/** Ruta dentro de la aplicacion, sin el context-path. */
	public static String of(jakarta.servlet.http.HttpServletRequest request) {
		return request.getRequestURI().substring(request.getContextPath().length());
	}

	private SecurityPaths() {
	}
}
