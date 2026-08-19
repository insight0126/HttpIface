package com.http.iface.user;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.http.iface.security.AuthProperties;

@Component
@ConditionalOnProperty(prefix = "http-iface.auth", name = "enabled", havingValue = "true")
public class AdminBootstrap implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

	private final UserService userService;
	private final AuthProperties authProperties;

	public AdminBootstrap(UserService userService, AuthProperties authProperties) {
		this.userService = userService;
		this.authProperties = authProperties;
	}

	@Override
	public void run(ApplicationArguments args) {
		userService.ensureBootstrapAdmin();
		log.info(
				"Auth enabled. Bootstrap admin is '{}' if the user table was empty. Change the default password immediately.",
				authProperties.getBootstrapAdminUsername());
	}
}
