package com.http.iface.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.http.iface.support.LocalEchoServer;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
		"http-iface.auth.enabled=true",
		"http-iface.auth.force-change-bootstrap-password=true",
		"http-iface.auth.bootstrap-admin-username=admin",
		"http-iface.auth.bootstrap-admin-password=ChangeMe_now"
})
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class AuthApiTest {

	private static LocalEchoServer echo;
	private static MockHttpSession adminSession;
	private static MockHttpSession userSession;

	@Autowired
	private MockMvc mockMvc;

	@BeforeAll
	static void startEcho() throws Exception {
		echo = LocalEchoServer.start();
	}

	@AfterAll
	static void stopEcho() {
		if (echo != null) {
			echo.close();
		}
	}

	@Test
	@Order(1)
	@DisplayName("未登录 health 仍可用")
	void healthIsPublic() throws Exception {
		mockMvc.perform(get("/api/health"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("UP"));
	}

	@Test
	@Order(2)
	@DisplayName("未登录 send / 集合 返回 401")
	void apiRequiresLogin() throws Exception {
		mockMvc.perform(post("/api/http/send")
						.contentType(MediaType.APPLICATION_JSON)
						.content(sendBody()))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("未登录"));
		mockMvc.perform(get("/api/collections"))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/auth/me"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	@Order(3)
	@DisplayName("错误密码不泄露账号是否存在")
	void loginFailureIsGeneric() throws Exception {
		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"nobody\",\"password\":\"wrong-password\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("用户名或密码错误"));
	}

	@Test
	@Order(4)
	@DisplayName("引导管理员首次须改密，改完后可发送")
	void bootstrapAdminMustChangeThenSend() throws Exception {
		MvcResult login = mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"admin\",\"password\":\"ChangeMe_now\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.mustChangePassword").value(true))
				.andExpect(jsonPath("$.role").value("ADMIN"))
				.andReturn();
		adminSession = (MockHttpSession) login.getRequest().getSession();

		mockMvc.perform(post("/api/http/send")
						.session(adminSession)
						.contentType(MediaType.APPLICATION_JSON)
						.content(sendBody()))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.message").value("请先修改密码"));

		mockMvc.perform(post("/api/auth/password")
						.session(adminSession)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"oldPassword\":\"ChangeMe_now\",\"newPassword\":\"AdminPass1\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.mustChangePassword").value(false));

		mockMvc.perform(post("/api/http/send")
						.session(adminSession)
						.contentType(MediaType.APPLICATION_JSON)
						.content(sendBody()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.statusCode").value(200));
	}

	@Test
	@Order(5)
	@DisplayName("ADMIN 可创建 USER；USER 不能调用户管理")
	void userCannotManageUsers() throws Exception {
		mockMvc.perform(post("/api/users")
						.session(adminSession)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"alice\",\"password\":\"AlicePass1\",\"role\":\"USER\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value("alice"))
				.andExpect(jsonPath("$.role").value("USER"))
				.andExpect(jsonPath("$.passwordHash").doesNotExist());

		MvcResult login = mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"alice\",\"password\":\"AlicePass1\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.mustChangePassword").value(true))
				.andReturn();
		userSession = (MockHttpSession) login.getRequest().getSession();

		mockMvc.perform(post("/api/auth/password")
						.session(userSession)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"oldPassword\":\"AlicePass1\",\"newPassword\":\"AlicePass2\"}"))
				.andExpect(status().isOk());

		mockMvc.perform(get("/api/users").session(userSession))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/users").session(adminSession))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].username").exists());
	}

	@Test
	@Order(6)
	@DisplayName("连续错密 3 次锁定；锁定期内正确密码仍拒绝")
	void lockAfterThreeFailures() throws Exception {
		mockMvc.perform(post("/api/users")
						.session(adminSession)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"lockee\",\"password\":\"Lockee_pw1\",\"role\":\"USER\"}"))
				.andExpect(status().isOk());

		String wrong = "{\"username\":\"lockee\",\"password\":\"bad-password\"}";
		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(wrong))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(wrong))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(wrong))
				.andExpect(status().isLocked())
				.andExpect(jsonPath("$.message").value("账号已锁定，请 30 分钟后再试"));
		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"lockee\",\"password\":\"Lockee_pw1\"}"))
				.andExpect(status().isLocked())
				.andExpect(jsonPath("$.message").value("账号已锁定，请 30 分钟后再试"));
	}

	@Test
	@Order(7)
	@DisplayName("退出后会话失效")
	void logoutInvalidatesSession() throws Exception {
		mockMvc.perform(post("/api/auth/logout").session(adminSession))
				.andExpect(status().isOk());
		mockMvc.perform(get("/api/auth/me").session(adminSession))
				.andExpect(status().isUnauthorized());
	}

	private String sendBody() {
		return """
				{
				  "name": "auth-echo",
				  "method": "GET",
				  "url": "%s/echo",
				  "headers": [],
				  "query": [],
				  "body": {"type":"NONE","raw":"","rawLanguage":"json","urlencoded":[],"formData":[]}
				}
				""".formatted(echo.baseUrl());
	}
}
