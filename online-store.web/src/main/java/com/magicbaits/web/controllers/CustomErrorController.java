package com.magicbaits.web.controllers;

import java.io.IOException;

import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;

import com.magicbaits.web.utils.RelativeUrl;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Controller
public class CustomErrorController implements ErrorController {

	@RequestMapping("/error")
	public void handleError(HttpServletRequest request, HttpServletResponse response) throws IOException {
		Object status = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
		Object uri = request.getAttribute(RequestDispatcher.ERROR_REQUEST_URI);
		int code = (status != null) ? (Integer) status : HttpServletResponse.SC_NOT_FOUND;

		// Solo un 404 de navegacion va a la pagina de error; el resto conserva su codigo
		if (code == HttpServletResponse.SC_NOT_FOUND && uri != null && request.getMethod().equals("GET")) {
			String path = uri.toString().substring(request.getContextPath().length());
			response.sendRedirect(RelativeUrl.to(path, "404.html"));
		} else {
			response.setStatus(code);
		}
	}
}
