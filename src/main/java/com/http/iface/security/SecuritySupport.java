package com.http.iface.security;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecuritySupport {

	public static final String LOGIN_AT_ATTR = "httpIface.loginAt";

	private SecuritySupport() {
	}

	public static AppPrincipal currentPrincipal() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || !(authentication.getPrincipal() instanceof AppPrincipal principal)) {
			return null;
		}
		return principal;
	}

	public static AppPrincipal requirePrincipal() {
		AppPrincipal principal = currentPrincipal();
		if (principal == null) {
			throw new AuthException(HttpStatus.UNAUTHORIZED, "未登录");
		}
		return principal;
	}
}
