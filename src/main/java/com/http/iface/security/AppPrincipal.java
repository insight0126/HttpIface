package com.http.iface.security;

import java.security.Principal;

public record AppPrincipal(
		Long id,
		String username,
		String displayName,
		String role,
		boolean mustChangePassword) implements Principal {

	@Override
	public String getName() {
		return username;
	}

	public boolean isAdmin() {
		return "ADMIN".equals(role);
	}
}
