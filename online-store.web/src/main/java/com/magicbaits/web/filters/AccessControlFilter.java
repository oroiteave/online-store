package com.magicbaits.web.filters;

import static com.magicbaits.persistence.dto.RoleDto.ADMIN_ROLE_NAME;

import java.io.IOException;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.magicbaits.persistence.enteties.User;
import com.magicbaits.web.utils.RelativeUrl;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/** Protege paginas y endpoints segun la sesion y el rol del usuario. */
@Component
public class AccessControlFilter implements Filter {

	private enum Level { PUBLIC, USER, ADMIN }

	private static final Set<String> USER_PATHS = Set.of("/panel.html", "/profile-page.html", "/checkout.html",
			"/purchases.html", "/address", "/address/user", "/purchase/user", "/user/password", "/user/email");

	private static final Set<String> ADMIN_PATHS = Set.of("/product/add", "/product/update", "/product/delete",
			"/purchase/pages", "/address/purchase");

	@Override
	public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
			throws IOException, ServletException {
		HttpServletRequest httpRequest = (HttpServletRequest) request;
		HttpServletResponse httpResponse = (HttpServletResponse) response;

		String path = httpRequest.getServletPath();
		Level required = requiredLevel(httpRequest.getMethod(), path);

		if (required != Level.PUBLIC) {
			HttpSession session = httpRequest.getSession(false);
			User user = (session != null) ? (User) session.getAttribute("loggedInUser") : null;
			boolean allowed = user != null
					&& (required == Level.USER || ADMIN_ROLE_NAME.equals(user.getRoleName()));
			if (!allowed) {
				if (path.endsWith(".html")) {
					httpResponse.sendRedirect(RelativeUrl.to(path, "sign-in.html"));
				} else {
					httpResponse.setStatus(user == null ? 401 : 403);
				}
				return;
			}
		}
		chain.doFilter(request, response);
	}

	private Level requiredLevel(String method, String path) {
		if (path.startsWith("/admin/") || ADMIN_PATHS.contains(path)) {
			return Level.ADMIN;
		}
		boolean read = method.equals("GET") || method.equals("HEAD");
		if (path.equals("/purchase")) {
			return method.equals("POST") ? Level.USER : Level.ADMIN;
		}
		if (path.equals("/user")) {
			if (method.equals("POST")) {
				return Level.PUBLIC; // registro
			}
			return read ? Level.ADMIN : Level.USER;
		}
		return USER_PATHS.contains(path) ? Level.USER : Level.PUBLIC;
	}
}
