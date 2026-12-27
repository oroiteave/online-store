package com.magicbaits.web.security;

import java.io.IOException;

import org.springframework.web.filter.OncePerRequestFilter;

import com.magicbaits.web.utils.RelativeUrl;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Rechaza el login antes de comprobar la contrasena si hay demasiados fallos. */
public class LoginThrottleFilter extends OncePerRequestFilter {

	private final LoginAttemptService attempts;

	public LoginThrottleFilter(LoginAttemptService attempts) {
		this.attempts = attempts;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		if ("POST".equals(request.getMethod()) && SecurityPaths.LOGIN.equals(SecurityPaths.of(request))
				&& attempts.isBlocked(request.getParameter("email"), request.getRemoteAddr())) {
			request.getSession().setAttribute("errorMessage",
					"Demasiados intentos fallidos. Vuelve a probar en 15 minutos.");
			response.sendRedirect(RelativeUrl.to(SecurityPaths.LOGIN, "sign-in.html"));
			return;
		}
		chain.doFilter(request, response);
	}
}
