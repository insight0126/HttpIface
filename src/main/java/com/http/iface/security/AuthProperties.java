package com.http.iface.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "http-iface.auth")
public class AuthProperties {

	private boolean enabled = true;
	private int sessionTimeoutSeconds = 864_000;
	private int maxFailedAttempts = 3;
	private int lockMinutes = 30;
	private int passwordMinLength = 8;
	private String bootstrapAdminUsername = "admin";
	private String bootstrapAdminPassword = "ChangeMe_now";
	private boolean forceChangeBootstrapPassword = true;

	public boolean isEnabled() {
		return enabled;
	}

	public void setEnabled(boolean enabled) {
		this.enabled = enabled;
	}

	public int getSessionTimeoutSeconds() {
		return sessionTimeoutSeconds;
	}

	public void setSessionTimeoutSeconds(int sessionTimeoutSeconds) {
		this.sessionTimeoutSeconds = sessionTimeoutSeconds;
	}

	public int getMaxFailedAttempts() {
		return maxFailedAttempts;
	}

	public void setMaxFailedAttempts(int maxFailedAttempts) {
		this.maxFailedAttempts = maxFailedAttempts;
	}

	public int getLockMinutes() {
		return lockMinutes;
	}

	public void setLockMinutes(int lockMinutes) {
		this.lockMinutes = lockMinutes;
	}

	public int getPasswordMinLength() {
		return passwordMinLength;
	}

	public void setPasswordMinLength(int passwordMinLength) {
		this.passwordMinLength = passwordMinLength;
	}

	public String getBootstrapAdminUsername() {
		return bootstrapAdminUsername;
	}

	public void setBootstrapAdminUsername(String bootstrapAdminUsername) {
		this.bootstrapAdminUsername = bootstrapAdminUsername;
	}

	public String getBootstrapAdminPassword() {
		return bootstrapAdminPassword;
	}

	public void setBootstrapAdminPassword(String bootstrapAdminPassword) {
		this.bootstrapAdminPassword = bootstrapAdminPassword;
	}

	public boolean isForceChangeBootstrapPassword() {
		return forceChangeBootstrapPassword;
	}

	public void setForceChangeBootstrapPassword(boolean forceChangeBootstrapPassword) {
		this.forceChangeBootstrapPassword = forceChangeBootstrapPassword;
	}
}
