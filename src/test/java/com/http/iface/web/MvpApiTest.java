package com.http.iface.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Base64;
import java.util.List;
import java.util.Map;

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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import com.http.iface.support.LocalEchoServer;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * MVP acceptance-oriented API tests (A-M-01 ~ A-M-06, A-M-08, A-M-10 partial).
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class MvpApiTest {

	private static LocalEchoServer echo;

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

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
	@DisplayName("TC-API-01 健康检查")
	void health() throws Exception {
		mockMvc.perform(get("/api/health"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("UP"))
				.andExpect(jsonPath("$.product").value("HttpIface"));
	}

	@Test
	@Order(2)
	@DisplayName("TC-API-02 GET 发送：Query/Header 生效，返回状态码/耗时/大小/JSON 格式化")
	void sendGetWithQueryAndHeader() throws Exception {
		String body = """
				{
				  "name": "get-echo",
				  "method": "GET",
				  "url": "%s/echo",
				  "headers": [{"key":"X-Test-Header","value":"abc","enabled":true,"type":"text"}],
				  "query": [{"key":"q","value":"1","enabled":true,"type":"text"}],
				  "body": {"type":"NONE","raw":"","rawLanguage":"json","urlencoded":[],"formData":[]}
				}
				""".formatted(echo.baseUrl());

		MvcResult result = mockMvc.perform(post("/api/http/send")
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.statusCode").value(200))
				.andExpect(jsonPath("$.elapsedMs").isNumber())
				.andExpect(jsonPath("$.sizeBytes").isNumber())
				.andExpect(jsonPath("$.headers").exists())
				.andExpect(jsonPath("$.bodyFormatted").exists())
				.andExpect(jsonPath("$.errorMessage").value(""))
				.andReturn();

		JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
		assertThat(json.get("body").asString()).contains("\"method\":\"GET\"");
		assertThat(json.get("body").asString()).contains("q=1");
		assertThat(json.get("elapsedMs").asLong()).isGreaterThanOrEqualTo(0);
		assertThat(headerNames(json.get("headers"))).anyMatch(name -> name.equalsIgnoreCase("X-Echo"));
		assertThat(echo.lastQuery()).contains("q=1");
		assertThat(echo.lastMethod()).isEqualTo("GET");
	}

	private static java.util.Set<String> headerNames(JsonNode headersNode) {
		java.util.Set<String> names = new java.util.LinkedHashSet<>();
		headersNode.propertyNames().forEach(names::add);
		return names;
	}

	@Test
	@Order(3)
	@DisplayName("TC-API-03 POST raw JSON")
	void sendPostRawJson() throws Exception {
		String body = """
				{
				  "method": "POST",
				  "url": "%s/echo",
				  "headers": [],
				  "query": [],
				  "body": {
				    "type": "RAW",
				    "raw": "{\\"hello\\":\\"world\\"}",
				    "rawLanguage": "json",
				    "urlencoded": [],
				    "formData": []
				  }
				}
				""".formatted(echo.baseUrl());

		mockMvc.perform(post("/api/http/send?saveHistory=false")
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.statusCode").value(200));

		assertThat(echo.lastMethod()).isEqualTo("POST");
		assertThat(echo.lastBody()).contains("hello");
	}

	@Test
	@Order(4)
	@DisplayName("TC-API-04 PUT / DELETE")
	void sendPutAndDelete() throws Exception {
		String put = """
				{"method":"PUT","url":"%s/echo","headers":[],"query":[],
				 "body":{"type":"RAW","raw":"x","rawLanguage":"text","urlencoded":[],"formData":[]}}
				""".formatted(echo.baseUrl());
		mockMvc.perform(post("/api/http/send?saveHistory=false")
						.contentType(MediaType.APPLICATION_JSON)
						.content(put))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.statusCode").value(200));
		assertThat(echo.lastMethod()).isEqualTo("PUT");

		String del = """
				{"method":"DELETE","url":"%s/echo","headers":[],"query":[],
				 "body":{"type":"NONE","raw":"","rawLanguage":"json","urlencoded":[],"formData":[]}}
				""".formatted(echo.baseUrl());
		mockMvc.perform(post("/api/http/send?saveHistory=false")
						.contentType(MediaType.APPLICATION_JSON)
						.content(del))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.statusCode").value(200));
		assertThat(echo.lastMethod()).isEqualTo("DELETE");
	}

	@Test
	@Order(5)
	@DisplayName("TC-API-05 Body: urlencoded + form-data(file)")
	void sendUrlencodedAndFormData() throws Exception {
		String urlencoded = """
				{
				  "method":"POST","url":"%s/echo","headers":[],"query":[],
				  "body":{
				    "type":"URLENCODED",
				    "raw":"",
				    "rawLanguage":"json",
				    "urlencoded":[{"key":"a","value":"1","enabled":true,"type":"text"}],
				    "formData":[]
				  }
				}
				""".formatted(echo.baseUrl());
		mockMvc.perform(post("/api/http/send?saveHistory=false")
						.contentType(MediaType.APPLICATION_JSON)
						.content(urlencoded))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.statusCode").value(200));
		assertThat(echo.lastBody()).contains("a=1");

		String fileB64 = Base64.getEncoder().encodeToString("file-bytes".getBytes());
		String formData = """
				{
				  "method":"POST","url":"%s/echo","headers":[],"query":[],
				  "body":{
				    "type":"FORM_DATA",
				    "raw":"",
				    "rawLanguage":"json",
				    "urlencoded":[],
				    "formData":[
				      {"key":"f","value":"demo.txt","enabled":true,"type":"file","fileName":"demo.txt","fileBase64":"%s"},
				      {"key":"note","value":"hi","enabled":true,"type":"text"}
				    ]
				  }
				}
				""".formatted(echo.baseUrl(), fileB64);
		mockMvc.perform(post("/api/http/send?saveHistory=false")
						.contentType(MediaType.APPLICATION_JSON)
						.content(formData))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.statusCode").value(200));
		assertThat(echo.lastBody()).contains("file-bytes");
		assertThat(echo.lastBody()).contains("hi");
	}

	@Test
	@Order(6)
	@DisplayName("TC-API-06 非法 URL / 连接失败返回错误信息，不抛 500")
	void sendFailureReturnsErrorMessage() throws Exception {
		String body = """
				{"method":"GET","url":"http://127.0.0.1:1/nope","headers":[],"query":[],
				 "body":{"type":"NONE","raw":"","rawLanguage":"json","urlencoded":[],"formData":[]}}
				""";
		MvcResult result = mockMvc.perform(post("/api/http/send?saveHistory=false")
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.statusCode").value(0))
				.andReturn();
		JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
		assertThat(json.get("errorMessage").asString()).isNotBlank();
	}

	@Test
	@Order(7)
	@DisplayName("TC-API-07 集合：创建→保存请求→读取→更新→删除（A-M-01/05）")
	void collectionCrud() throws Exception {
		MvcResult created = mockMvc.perform(post("/api/collections")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"mvp-suite\",\"description\":\"api tests\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.name").value("mvp-suite"))
				.andReturn();
		long collectionId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

		String requestJson = """
				{"name":"users","method":"GET","url":"https://example.com/users","headers":[],"query":[],
				 "body":{"type":"NONE","raw":"","rawLanguage":"json","urlencoded":[],"formData":[]}}
				""";
		MvcResult saved = mockMvc.perform(post("/api/collections/" + collectionId + "/requests")
						.contentType(MediaType.APPLICATION_JSON)
						.content(requestJson))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.method").value("GET"))
				.andReturn();
		long requestId = objectMapper.readTree(saved.getResponse().getContentAsString()).get("id").asLong();

		mockMvc.perform(get("/api/collections/requests/" + requestId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.request.url").value("https://example.com/users"))
				.andExpect(jsonPath("$.request.method").value("GET"));

		String updated = """
				{"name":"users-v2","method":"POST","url":"https://example.com/users","headers":[],"query":[],
				 "body":{"type":"RAW","raw":"{}","rawLanguage":"json","urlencoded":[],"formData":[]}}
				""";
		mockMvc.perform(put("/api/collections/" + collectionId + "/requests/" + requestId)
						.contentType(MediaType.APPLICATION_JSON)
						.content(updated))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.method").value("POST"))
				.andExpect(jsonPath("$.name").value("users-v2"));

		mockMvc.perform(delete("/api/collections/requests/" + requestId))
				.andExpect(status().isOk());
		mockMvc.perform(get("/api/collections/requests/" + requestId))
				.andExpect(status().isNotFound());

		mockMvc.perform(delete("/api/collections/" + collectionId))
				.andExpect(status().isOk());
	}

	@Test
	@Order(8)
	@DisplayName("TC-API-08 批量保存 100 个请求不丢失（A-M-05）")
	@Transactional
	void saveOneHundredRequests() throws Exception {
		MvcResult created = mockMvc.perform(post("/api/collections")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"bulk-100\"}"))
				.andExpect(status().isOk())
				.andReturn();
		long collectionId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

		for (int i = 0; i < 100; i++) {
			String requestJson = """
					{"name":"r-%d","method":"GET","url":"https://example.com/%d","headers":[],"query":[],
					 "body":{"type":"NONE","raw":"","rawLanguage":"json","urlencoded":[],"formData":[]}}
					""".formatted(i, i);
			mockMvc.perform(post("/api/collections/" + collectionId + "/requests")
							.contentType(MediaType.APPLICATION_JSON)
							.content(requestJson))
					.andExpect(status().isOk());
		}

		MvcResult listed = mockMvc.perform(get("/api/collections/" + collectionId + "/requests"))
				.andExpect(status().isOk())
				.andReturn();
		JsonNode arr = objectMapper.readTree(listed.getResponse().getContentAsString());
		assertThat(arr.isArray()).isTrue();
		assertThat(arr.size()).isEqualTo(100);
	}

	@Test
	@Order(9)
	@DisplayName("TC-API-09 历史：发送写入、恢复、清空（A-M-06）")
	void historyLifecycle() throws Exception {
		mockMvc.perform(delete("/api/history")).andExpect(status().isOk());

		String body = """
				{"name":"hist","method":"GET","url":"%s/echo","headers":[],"query":[],
				 "body":{"type":"NONE","raw":"","rawLanguage":"json","urlencoded":[],"formData":[]}}
				""".formatted(echo.baseUrl());
		mockMvc.perform(post("/api/http/send")
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.statusCode").value(200));

		MvcResult list = mockMvc.perform(get("/api/history"))
				.andExpect(status().isOk())
				.andReturn();
		JsonNode histories = objectMapper.readTree(list.getResponse().getContentAsString());
		assertThat(histories.size()).isGreaterThanOrEqualTo(1);
		long id = histories.get(0).get("id").asLong();

		mockMvc.perform(get("/api/history/" + id))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.request.method").value("GET"))
				.andExpect(jsonPath("$.response.statusCode").value(200));

		mockMvc.perform(delete("/api/history")).andExpect(status().isOk());
		MvcResult empty = mockMvc.perform(get("/api/history")).andExpect(status().isOk()).andReturn();
		assertThat(objectMapper.readTree(empty.getResponse().getContentAsString()).size()).isZero();
	}

	@Test
	@Order(10)
	@DisplayName("TC-API-10 Query 与 URL 双向同步工具接口")
	void syncQueryUtility() throws Exception {
		String urlToTable = """
				{"direction":"url-to-table","url":"https://x.test/a?k=v&n=1","query":[]}
				""";
		MvcResult r1 = mockMvc.perform(post("/api/collections/utils/sync-query")
						.contentType(MediaType.APPLICATION_JSON)
						.content(urlToTable))
				.andExpect(status().isOk())
				.andReturn();
		JsonNode q = objectMapper.readTree(r1.getResponse().getContentAsString()).get("query");
		assertThat(q.size()).isEqualTo(2);

		String tableToUrl = objectMapper.writeValueAsString(Map.of(
				"direction", "table-to-url",
				"url", "https://x.test/a?old=1",
				"query", List.of(
						Map.of("key", "a", "value", "1", "enabled", true),
						Map.of("key", "b", "value", "2", "enabled", false))));
		MvcResult r2 = mockMvc.perform(post("/api/collections/utils/sync-query")
						.contentType(MediaType.APPLICATION_JSON)
						.content(tableToUrl))
				.andExpect(status().isOk())
				.andReturn();
		String url = objectMapper.readTree(r2.getResponse().getContentAsString()).get("url").asString();
		assertThat(url).contains("a=1");
		assertThat(url).doesNotContain("b=2");
		assertThat(url).doesNotContain("old=");
	}

	@Test
	@Order(11)
	@DisplayName("TC-API-11 耗时统计在延迟接口上合理（误差经验阈值）")
	void elapsedTimeReasonable() throws Exception {
		String body = """
				{"method":"GET","url":"%s/delay","headers":[],"query":[],
				 "body":{"type":"NONE","raw":"","rawLanguage":"json","urlencoded":[],"formData":[]}}
				""".formatted(echo.baseUrl());
		MvcResult result = mockMvc.perform(post("/api/http/send?saveHistory=false")
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.statusCode").value(200))
				.andReturn();
		long elapsed = objectMapper.readTree(result.getResponse().getContentAsString()).get("elapsedMs").asLong();
		assertThat(elapsed).isBetween(40L, 5000L);
	}
}
