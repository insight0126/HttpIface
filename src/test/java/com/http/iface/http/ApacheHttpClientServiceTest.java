package com.http.iface.http;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.Executors;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.http.iface.domain.BodyType;
import com.http.iface.domain.HttpMethod;
import com.http.iface.domain.HttpRequestModel;
import com.http.iface.domain.HttpResponseModel;
import com.http.iface.domain.KeyValuePair;
import com.http.iface.domain.RequestBodyModel;
import com.sun.net.httpserver.HttpServer;

class ApacheHttpClientServiceTest {

	private HttpServer server;
	private int port;
	private ApacheHttpClientService client;

	@BeforeEach
	void setUp() throws IOException {
		server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext("/echo", exchange -> {
			byte[] body = exchange.getRequestBody().readAllBytes();
			String response = "{\"method\":\"" + exchange.getRequestMethod()
					+ "\",\"query\":\"" + exchange.getRequestURI().getRawQuery()
					+ "\",\"body\":" + (body.length == 0 ? "\"\"" : "\"" + new String(body, StandardCharsets.UTF_8).replace("\"", "\\\"") + "\"")
					+ "}";
			byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
			exchange.getResponseHeaders().add("Content-Type", "application/json");
			exchange.sendResponseHeaders(200, bytes.length);
			try (OutputStream os = exchange.getResponseBody()) {
				os.write(bytes);
			}
		});
		server.setExecutor(Executors.newSingleThreadExecutor());
		server.start();
		port = server.getAddress().getPort();
		client = new ApacheHttpClientService();
	}

	@AfterEach
	void tearDown() {
		server.stop(0);
		client.shutdown();
	}

	@Test
	void getWithQuery() {
		HttpRequestModel request = new HttpRequestModel(
				"t",
				HttpMethod.GET,
				"http://127.0.0.1:" + port + "/echo",
				List.of(KeyValuePair.of("X-Test", "1", true)),
				List.of(KeyValuePair.of("q", "v", true)),
				RequestBodyModel.none());
		HttpResponseModel response = client.execute(request);
		assertEquals(200, response.statusCode());
		assertTrue(response.body().contains("\"q=v\"") || response.body().contains("q=v"));
		assertTrue(response.elapsedMs() >= 0);
	}

	@Test
	void postRawJson() {
		HttpRequestModel request = new HttpRequestModel(
				"t",
				HttpMethod.POST,
				"http://127.0.0.1:" + port + "/echo",
				List.of(),
				List.of(),
				new RequestBodyModel(BodyType.RAW, "{\"ok\":true}", "json", List.of(), List.of()));
		HttpResponseModel response = client.execute(request);
		assertEquals(200, response.statusCode());
		assertTrue(response.bodyPreview().contains("ok"));
	}

	@Test
	void rejectsNonHttpScheme() {
		HttpRequestModel request = new HttpRequestModel(
				"t",
				HttpMethod.GET,
				"file:///etc/passwd",
				List.of(),
				List.of(),
				RequestBodyModel.none());
		HttpResponseModel response = client.execute(request);
		assertEquals(0, response.statusCode());
		assertTrue(response.errorMessage().contains("http"));
	}
}
