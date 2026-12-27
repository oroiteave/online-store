package com.magicbaits.web.config;

import static com.magicbaits.persistence.dto.RoleDto.ADMIN_ROLE_NAME;

import java.io.IOException;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

import com.magicbaits.web.security.AppUserDetails;
import com.magicbaits.web.security.LoginAttemptService;
import com.magicbaits.web.security.LoginThrottleFilter;
import com.magicbaits.web.security.SecurityPaths;
import com.magicbaits.web.utils.RelativeUrl;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Configuration
public class SecurityConfig {

	private static final String[] ADMIN_PATHS = { "/admin/**", "/product/add", "/product/update", "/product/delete",
			"/purchase/pages", "/address/purchase" };

	private static final String[] USER_PATHS = { "/panel.html", "/profile-page.html", "/checkout.html",
			"/purchases.html", "/address", "/address/user", "/purchase/user", "/user/password", "/user/email" };

	private static CsrfTokenRequestAttributeHandler csrfHandler() {
		CsrfTokenRequestAttributeHandler handler = new CsrfTokenRequestAttributeHandler();
		handler.setCsrfRequestAttributeName(null); // genera la cookie tambien en paginas estaticas
		return handler;
	}

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http, LoginAttemptService attempts) throws Exception {
		http
			.csrf(csrf -> csrf
				.csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
				.csrfTokenRequestHandler(csrfHandler()))
			.authorizeHttpRequests(authz -> authz
				.requestMatchers(ADMIN_PATHS).hasAuthority(ADMIN_ROLE_NAME)
				.requestMatchers(USER_PATHS).authenticated()
				.requestMatchers(HttpMethod.POST, "/purchase").authenticated()
				.requestMatchers("/purchase").hasAuthority(ADMIN_ROLE_NAME)
				.requestMatchers(HttpMethod.POST, "/user").permitAll() // registro
				.requestMatchers(HttpMethod.GET, "/user").hasAuthority(ADMIN_ROLE_NAME)
				.requestMatchers(HttpMethod.HEAD, "/user").hasAuthority(ADMIN_ROLE_NAME)
				.requestMatchers("/user").authenticated()
				.anyRequest().permitAll())
			.formLogin(form -> form
				.loginPage("/sign-in.html")
				.loginProcessingUrl(SecurityPaths.LOGIN)
				.usernameParameter("email")
				.successHandler((request, response, authentication) -> {
					AppUserDetails user = (AppUserDetails) authentication.getPrincipal();
					attempts.succeeded(user.email(), request.getRemoteAddr());
					request.getSession().removeAttribute("errorMessage");
					String target = ADMIN_ROLE_NAME.equals(user.roleName()) ? "admin/panel.html" : "index.html";
					response.sendRedirect(RelativeUrl.to(SecurityPaths.LOGIN, target));
				})
				.failureHandler((request, response, exception) -> {
					attempts.failed(request.getParameter("email"), request.getRemoteAddr());
					// el mismo mensaje en ambos casos para no revelar que emails existen
					request.getSession().setAttribute("errorMessage", "Email o contraseña incorrectos");
					response.sendRedirect(RelativeUrl.to(SecurityPaths.LOGIN, "sign-in.html"));
				}))
			.logout(logout -> logout
				.logoutUrl(SecurityPaths.LOGOUT)
				.logoutSuccessHandler((request, response, authentication) ->
					response.sendRedirect(RelativeUrl.to(SecurityPaths.LOGOUT, "index.html"))))
			.exceptionHandling(errors -> errors
				.authenticationEntryPoint((request, response, exception) ->
					reject(request, response, HttpServletResponse.SC_UNAUTHORIZED))
				.accessDeniedHandler((request, response, exception) ->
					reject(request, response, HttpServletResponse.SC_FORBIDDEN)))
			.addFilterBefore(new LoginThrottleFilter(attempts), UsernamePasswordAuthenticationFilter.class);
		return http.build();
	}

	/** Las paginas llevan al login; la API responde con el codigo de error. */
	private static void reject(HttpServletRequest request, HttpServletResponse response, int status)
			throws IOException {
		String path = SecurityPaths.of(request);
		if (path.endsWith(".html")) {
			response.sendRedirect(RelativeUrl.to(path, "sign-in.html"));
		} else {
			response.setStatus(status);
		}
	}
}
