package com.http.iface.user;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.http.iface.security.AppPrincipal;
import com.http.iface.security.AuthException;
import com.http.iface.security.AuthProperties;
import com.http.iface.service.NotFoundException;

@Service
public class UserService {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final AuthProperties authProperties;

	public UserService(
			UserRepository userRepository,
			PasswordEncoder passwordEncoder,
			AuthProperties authProperties) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.authProperties = authProperties;
	}

	public static String normalizeUsername(String raw) {
		if (raw == null) {
			return "";
		}
		return raw.trim().toLowerCase(Locale.ROOT);
	}

	@Transactional(noRollbackFor = AuthException.class)
	public AppPrincipal login(String rawUsername, String password) {
		String username = normalizeUsername(rawUsername);
		if (username.isEmpty() || password == null || password.isEmpty()) {
			throw new AuthException(HttpStatus.UNAUTHORIZED, "用户名或密码错误");
		}
		UserEntity user = userRepository.findByUsername(username).orElse(null);
		if (user == null) {
			throw new AuthException(HttpStatus.UNAUTHORIZED, "用户名或密码错误");
		}
		Instant now = Instant.now();
		if (user.getLockedUntil() != null && now.isBefore(user.getLockedUntil())) {
			throw new AuthException(HttpStatus.LOCKED, "账号已锁定，请 " + authProperties.getLockMinutes() + " 分钟后再试");
		}
		if (user.getLockedUntil() != null && !now.isBefore(user.getLockedUntil())) {
			user.setLockedUntil(null);
			user.setFailedAttempts(0);
		}
		if (!user.isEnabled()) {
			throw new AuthException(HttpStatus.UNAUTHORIZED, "账号已禁用");
		}
		if (!passwordEncoder.matches(password, user.getPasswordHash())) {
			int next = user.getFailedAttempts() + 1;
			user.setFailedAttempts(next);
			if (next >= authProperties.getMaxFailedAttempts()) {
				user.setLockedUntil(now.plusSeconds(authProperties.getLockMinutes() * 60L));
				userRepository.save(user);
				throw new AuthException(HttpStatus.LOCKED, "账号已锁定，请 " + authProperties.getLockMinutes() + " 分钟后再试");
			}
			userRepository.save(user);
			throw new AuthException(HttpStatus.UNAUTHORIZED, "用户名或密码错误");
		}
		user.setFailedAttempts(0);
		user.setLockedUntil(null);
		userRepository.save(user);
		return toPrincipal(user);
	}

	@Transactional
	public AppPrincipal changeOwnPassword(Long userId, String oldPassword, String newPassword) {
		UserEntity user = userRepository.findById(userId)
				.orElseThrow(() -> new NotFoundException("用户不存在"));
		if (oldPassword == null || !passwordEncoder.matches(oldPassword, user.getPasswordHash())) {
			throw new AuthException(HttpStatus.UNAUTHORIZED, "原密码不正确");
		}
		validateNewPassword(newPassword, oldPassword);
		user.setPasswordHash(passwordEncoder.encode(newPassword));
		user.setMustChangePassword(false);
		userRepository.save(user);
		return toPrincipal(user);
	}

	@Transactional(readOnly = true)
	public AppPrincipal requireFresh(Long userId) {
		UserEntity user = userRepository.findById(userId)
				.orElseThrow(() -> new AuthException(HttpStatus.UNAUTHORIZED, "未登录"));
		if (!user.isEnabled()) {
			throw new AuthException(HttpStatus.UNAUTHORIZED, "账号已禁用");
		}
		return toPrincipal(user);
	}

	@Transactional(readOnly = true)
	public List<Map<String, Object>> listUsers() {
		return userRepository.findAll().stream().map(this::toPublic).toList();
	}

	@Transactional
	public Map<String, Object> createUser(String rawUsername, String password, String displayName, String role) {
		String username = normalizeUsername(rawUsername);
		if (username.isEmpty()) {
			throw new IllegalArgumentException("请输入用户名");
		}
		if (userRepository.existsByUsername(username)) {
			throw new IllegalArgumentException("用户名已存在");
		}
		validateNewPassword(password, null);
		String normalizedRole = normalizeRole(role);
		UserEntity user = new UserEntity();
		user.setUsername(username);
		user.setPasswordHash(passwordEncoder.encode(password));
		user.setDisplayName(blankToNull(displayName));
		user.setRole(normalizedRole);
		user.setEnabled(true);
		user.setMustChangePassword(true);
		user.setFailedAttempts(0);
		userRepository.save(user);
		return toPublic(user);
	}

	@Transactional
	public Map<String, Object> patchUser(Long id, Long currentUserId, Boolean enabled, String role, String newPassword) {
		UserEntity user = userRepository.findById(id).orElseThrow(() -> new NotFoundException("用户不存在"));
		if (enabled != null) {
			if (!enabled && currentUserId.equals(id)) {
				throw new IllegalArgumentException("不能禁用当前登录账号");
			}
			if (!enabled && "ADMIN".equals(user.getRole())
					&& user.isEnabled()
					&& userRepository.countByRoleAndEnabledTrue("ADMIN") <= 1) {
				throw new IllegalArgumentException("不能禁用最后一个管理员");
			}
			user.setEnabled(enabled);
		}
		if (role != null && !role.isBlank()) {
			String normalizedRole = normalizeRole(role);
			if (!"ADMIN".equals(normalizedRole)
					&& "ADMIN".equals(user.getRole())
					&& user.isEnabled()
					&& userRepository.countByRoleAndEnabledTrue("ADMIN") <= 1) {
				throw new IllegalArgumentException("不能取消最后一个管理员");
			}
			user.setRole(normalizedRole);
		}
		if (newPassword != null && !newPassword.isBlank()) {
			validateNewPassword(newPassword, null);
			user.setPasswordHash(passwordEncoder.encode(newPassword));
			user.setMustChangePassword(true);
			user.setFailedAttempts(0);
			user.setLockedUntil(null);
		}
		userRepository.save(user);
		return toPublic(user);
	}

	@Transactional
	public void ensureBootstrapAdmin() {
		if (userRepository.count() > 0) {
			return;
		}
		String username = normalizeUsername(authProperties.getBootstrapAdminUsername());
		String password = authProperties.getBootstrapAdminPassword();
		if (username.isEmpty() || password == null || password.isBlank()) {
			throw new IllegalStateException("http-iface.auth.bootstrap-admin-username/password 不能为空");
		}
		UserEntity admin = new UserEntity();
		admin.setUsername(username);
		admin.setPasswordHash(passwordEncoder.encode(password));
		admin.setDisplayName("Administrator");
		admin.setRole("ADMIN");
		admin.setEnabled(true);
		admin.setMustChangePassword(authProperties.isForceChangeBootstrapPassword());
		admin.setFailedAttempts(0);
		userRepository.save(admin);
	}

	private void validateNewPassword(String newPassword, String oldPassword) {
		int min = authProperties.getPasswordMinLength();
		if (newPassword == null || newPassword.length() < min) {
			throw new IllegalArgumentException("新密码长度至少 " + min + " 位");
		}
		if (oldPassword != null && newPassword.equals(oldPassword)) {
			throw new IllegalArgumentException("新密码不能与原密码相同");
		}
	}

	private static String normalizeRole(String role) {
		String value = role == null ? "USER" : role.trim().toUpperCase(Locale.ROOT);
		if (!"ADMIN".equals(value) && !"USER".equals(value)) {
			throw new IllegalArgumentException("角色只能是 ADMIN 或 USER");
		}
		return value;
	}

	private static String blankToNull(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return value.trim();
	}

	public AppPrincipal toPrincipal(UserEntity user) {
		String display = user.getDisplayName() == null || user.getDisplayName().isBlank()
				? user.getUsername()
				: user.getDisplayName();
		return new AppPrincipal(
				user.getId(),
				user.getUsername(),
				display,
				user.getRole(),
				user.isMustChangePassword());
	}

	public Map<String, Object> toPublic(UserEntity user) {
		return Map.of(
				"id", user.getId(),
				"username", user.getUsername(),
				"displayName", user.getDisplayName() == null ? "" : user.getDisplayName(),
				"role", user.getRole(),
				"enabled", user.isEnabled(),
				"mustChangePassword", user.isMustChangePassword(),
				"createdAt", user.getCreatedAt() == null ? "" : user.getCreatedAt().toString());
	}

	public Map<String, Object> toMe(AppPrincipal principal) {
		return Map.of(
				"id", principal.id(),
				"username", principal.username(),
				"displayName", principal.displayName(),
				"role", principal.role(),
				"mustChangePassword", principal.mustChangePassword(),
				"authEnabled", authProperties.isEnabled());
	}
}
