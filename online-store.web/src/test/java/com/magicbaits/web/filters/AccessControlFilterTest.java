package com.magicbaits.web.filters;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import com.magicbaits.persistence.enteties.User;
import com.magicbaits.persistence.enteties.impl.DefaultUser;

class AccessControlFilterTest {

	@ParameterizedTest(name = "{0} {1} como {2} -> {3}")
	@CsvSource({
			"GET, /product, anon, 200",
			"POST, /user, anon, 200",
			"GET, /user, anon, 401",
			"HEAD, /purchase, anon, 401",
			"POST, /purchase, anon, 401",
			"POST, /purchase, ROLE_CUSTOMER, 200",
			"GET, /purchase, ROLE_CUSTOMER, 403",
			"DELETE, /product/delete, ROLE_CUSTOMER, 403",
			"GET, /admin/add-product.html, ROLE_CUSTOMER, 302",
			"GET, /checkout.html, anon, 302",
			"DELETE, /product/delete, ROLE_ADMIN, 200" })
	void appliesAccessRules(String method, String path, String role, int expected) throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest(method, path);
		request.setServletPath(path);
		if (!role.equals("anon")) {
			User user = new DefaultUser();
			user.setRoleName(role);
			request.getSession().setAttribute("loggedInUser", user);
		}
		MockHttpServletResponse response = new MockHttpServletResponse();

		new AccessControlFilter().doFilter(request, response, new MockFilterChain());

		assertEquals(expected, response.getStatus());
	}
}
