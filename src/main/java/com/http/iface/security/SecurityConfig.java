package com.http.iface.security;

import java.io.IOException;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;

import com.http.iface.user.UserService;

import jakarta.servlet.http.HttpServletResponse;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	SecurityContextRepository securityContextRepository() {
		return new HttpSessionSecurityContextRepository();
	}

	@Bean
	SecurityFilterChain securityFilterChain(
			HttpSecurity http,
			AuthProperties authProperties,
			UserService userService) throws Exception {
		http.csrf(AbstractHttpConfigurer::disable);
		http.formLogin(AbstractHttpConfigurer::disable);
		http.httpBasic(AbstractHttpConfigurer::disable);
		http.logout(AbstractHttpConfigurer::disable);
		http.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED));
		http.securityContext(context -> context.securityContextRepository(securityContextRepository()));
		http.exceptionHandling(handling -> handling
				.authenticationEntryPoint((request, response, ex) -> writeJson(response, 401, "未登录"))
				.accessDeniedHandler((request, response, ex) -> writeJson(response, 403, "没有权限")));
		if (authProperties.isEnabled()) {
			http.authorizeHttpRequests(auth -> auth
					.requestMatchers(HttpMethod.GET, "/api/health").permitAll()
					.requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
					.requestMatchers("/", "/index.html", "/assets/**", "/favicon.ico").permitAll()
					.requestMatchers("/api/users", "/api/users/**").hasRole("ADMIN")
					.requestMatchers("/api/**").authenticated()
					.anyRequest().permitAll());
			http.addFilterAfter(new SessionGuardFilter(authProperties, userService), UsernamePasswordAuthenticationFilter.class);
		} else {
			http.authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
		}
		return http.build();
	}

	private static void writeJson(HttpServletResponse response, int status, String message) throws IOException {
		response.setStatus(status);
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setCharacterEncoding("UTF-8");
		response.getWriter().write("{\"message\":\"" + message + "\"}");
	}
}
