package com.magicbaits.web.utils;

/** Redirecciones relativas: funcionan en la raiz, con context-path o detras de un proxy con prefijo. */
public final class RelativeUrl {

	private RelativeUrl() {
	}

	/**
	 * @param currentPath ruta actual dentro de la aplicacion, por ejemplo /session/login
	 * @param target destino desde la raiz de la aplicacion, sin barra inicial
	 */
	public static String to(String currentPath, String target) {
		long depth = Math.max(0, currentPath.chars().filter(c -> c == '/').count() - 1);
		return "../".repeat((int) depth) + target;
	}
}
