package com.http.iface.web;

import java.time.Instant;
import java.util.Map;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.http.iface.security.AppPrincipal;
import com.http.iface.security.AuthProperties;
import com.http.iface.security.SecuritySupport;
import com.http.iface.user.UserService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final UserService userService;
	private final AuthProperties authProperties;
	private final SecurityContextRepository securityContextRepository;

	public AuthController(
			UserService userService,
			AuthProperties authProperties,
			SecurityContextRepository securityContextRepository) {
		this.userService = userService;
		this.authProperties = authProperties;
		this.securityContextRepository = securityContextRepository;
	}

	@PostMapping("/login")
	public Map<String, Object> login(
			@RequestBody(required = false) Map<String, String> body,
			HttpServletRequest request,
			HttpServletResponse response) {
		if (body == null) {
			body = Map.of();
		}
		AppPrincipal principal = userService.login(body.get("username"), body.get("password"));
		HttpSession old = request.getSession(false);
		if (old != null) {
			old.invalidate();
		}
		request.getSession(true);
		request.changeSessionId();
		HttpSession session = request.getSession();
		session.setMaxInactiveInterval(authProperties.getSessionTimeoutSeconds());
		session.setAttribute(SecuritySupport.LOGIN_AT_ATTR, Instant.now());
		UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
				principal,
				null,
				AuthorityUtils.createAuthorityList("ROLE_" + principal.role()));
		SecurityContext context = SecurityContextHolder.createEmptyContext();
		context.setAuthentication(authentication);
		SecurityContextHolder.setContext(context);
		securityContextRepository.saveContext(context, request, response);
		return userService.toMe(principal);
	}

	@PostMapping("/logout")
	public Map<String, Boolean> logout(HttpServletRequest request) {
		HttpSession session = request.getSession(false);
		if (session != null) {
			session.invalidate();
		}
		SecurityContextHolder.clearContext();
		return Map.of("ok", true);
	}

	@GetMapping("/me")
	public Map<String, Object> me() {
		if (!authProperties.isEnabled()) {
			return Map.of(
					"id", 0L,
					"username", "dev",
					"displayName", "开发模式",
					"role", "ADMIN",
					"mustChangePassword", false,
					"authEnabled", false);
		}
		AppPrincipal principal = SecuritySupport.requirePrincipal();
		principal = userService.requireFresh(principal.id());
		return userService.toMe(principal);
	}

	@PostMapping("/password")
	public Map<String, Object> changePassword(
			@RequestBody(required = false) Map<String, String> body,
			HttpServletRequest request,
			HttpServletResponse response) {
		if (body == null) {
			body = Map.of();
		}
		AppPrincipal current = SecuritySupport.requirePrincipal();
		AppPrincipal updated = userService.changeOwnPassword(
				current.id(),
				body.get("oldPassword"),
				body.get("newPassword"));
		UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
				updated,
				null,
				AuthorityUtils.createAuthorityList("ROLE_" + updated.role()));
		SecurityContext context = SecurityContextHolder.createEmptyContext();
		context.setAuthentication(authentication);
		SecurityContextHolder.setContext(context);
		securityContextRepository.saveContext(context, request, response);
		return userService.toMe(updated);
	}
}
