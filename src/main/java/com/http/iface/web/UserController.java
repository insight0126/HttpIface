package com.http.iface.web;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.http.iface.security.AppPrincipal;
import com.http.iface.security.SecuritySupport;
import com.http.iface.user.UserService;

@RestController
@RequestMapping("/api/users")
public class UserController {

	private final UserService userService;

	public UserController(UserService userService) {
		this.userService = userService;
	}

	@GetMapping
	public List<Map<String, Object>> list() {
		return userService.listUsers();
	}

	@PostMapping
	public Map<String, Object> create(@RequestBody(required = false) Map<String, String> body) {
		if (body == null) {
			body = Map.of();
		}
		return userService.createUser(
				body.get("username"),
				body.get("password"),
				body.get("displayName"),
				body.get("role"));
	}

	@PatchMapping("/{id}")
	public Map<String, Object> patch(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
		if (body == null) {
			body = Map.of();
		}
		AppPrincipal current = SecuritySupport.requirePrincipal();
		Boolean enabled = body.get("enabled") instanceof Boolean value ? value : null;
		String role = body.get("role") == null ? null : String.valueOf(body.get("role"));
		String newPassword = body.get("password") == null ? null : String.valueOf(body.get("password"));
		if (newPassword != null && (newPassword.isBlank() || "null".equals(newPassword))) {
			newPassword = null;
		}
		return userService.patchUser(id, current.id(), enabled, role, newPassword);
	}
}
