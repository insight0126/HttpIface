package com.http.iface;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

import com.http.iface.security.AuthProperties;

@SpringBootApplication(exclude = {
		org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration.class
})
@EnableConfigurationProperties(AuthProperties.class)
public class HttpIfaceApplication {

	public static void main(String[] args) {
		SpringApplication.run(HttpIfaceApplication.class, args);
	}

}
