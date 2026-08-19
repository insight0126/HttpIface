package com.http.iface.security;

import java.io.IOException;
import java.time.Instant;

import org.springframework.http.MediaType;

import com.http.iface.user.UserService;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.web.filter.OncePerRequestFilter;

public class SessionGuardFilter extends OncePerRequestFilter {

	private final AuthProperties authProperties;
	private final UserService userService;

	public SessionGuardFilter(AuthProperties authProperties, UserService userService) {
		this.authProperties = authProperties;
		this.userService = userService;
	}

	@Override
	protected void doFilterInternal(
			HttpServletRequest request,
			HttpServletResponse response,
			FilterChain filterChain) throws ServletException, IOException {
		if (!authProperties.isEnabled()) {
			filterChain.doFilter(request, response);
			return;
		}
		String path = request.getRequestURI();
		if (isPublic(path, request.getMethod())) {
			filterChain.doFilter(request, response);
			return;
		}
		AppPrincipal principal = SecuritySupport.currentPrincipal();
		if (principal == null) {
			filterChain.doFilter(request, response);
			return;
		}
		HttpSession session = request.getSession(false);
		if (session == null) {
			write(response, 401, "未登录");
			return;
		}
		Object loginAt = session.getAttribute(SecuritySupport.LOGIN_AT_ATTR);
		if (!(loginAt instanceof Instant instant)
				|| Instant.now().isAfter(instant.plusSeconds(authProperties.getSessionTimeoutSeconds()))) {
			session.invalidate();
			write(response, 401, "登录已过期，请重新登录");
			return;
		}
		try {
			AppPrincipal fresh = userService.requireFresh(principal.id());
			if (fresh.mustChangePassword() && !allowWhenMustChange(path, request.getMethod())) {
				write(response, 403, "请先修改密码");
				return;
			}
		} catch (AuthException ex) {
			if (session != null) {
				session.invalidate();
			}
			write(response, ex.getStatus().value(), ex.getMessage());
			return;
		}
		filterChain.doFilter(request, response);
	}

	private static boolean isPublic(String path, String method) {
		if ("GET".equalsIgnoreCase(method) && "/api/health".equals(path)) {
			return true;
		}
		return "POST".equalsIgnoreCase(method) && "/api/auth/login".equals(path);
	}

	private static boolean allowWhenMustChange(String path, String method) {
		if ("/api/auth/me".equals(path) && "GET".equalsIgnoreCase(method)) {
			return true;
		}
		if ("/api/auth/password".equals(path) && "POST".equalsIgnoreCase(method)) {
			return true;
		}
		return "/api/auth/logout".equals(path) && "POST".equalsIgnoreCase(method);
	}

	private static void write(HttpServletResponse response, int status, String message) throws IOException {
		response.setStatus(status);
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setCharacterEncoding("UTF-8");
		response.getWriter().write("{\"message\":\"" + message.replace("\"", "'") + "\"}");
	}
}
