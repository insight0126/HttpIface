package com.http.iface.support;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

/**
 * Lightweight local HTTP echo server for MVP tests (no external network).
 */
public final class LocalEchoServer implements AutoCloseable {

	private final HttpServer server;
	private final AtomicReference<String> lastMethod = new AtomicReference<>();
	private final AtomicReference<String> lastBody = new AtomicReference<>("");
	private final AtomicReference<String> lastQuery = new AtomicReference<>("");
	private final AtomicReference<String> lastHeader = new AtomicReference<>("");

	private LocalEchoServer(HttpServer server) {
		this.server = server;
	}

	public static LocalEchoServer start() throws IOException {
		HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		LocalEchoServer echo = new LocalEchoServer(server);
		server.createContext("/echo", echo::handleEcho);
		server.createContext("/delay", exchange -> {
			try {
				Thread.sleep(50);
			}
			catch (InterruptedException ex) {
				Thread.currentThread().interrupt();
			}
			byte[] bytes = "{\"delayed\":true}".getBytes(StandardCharsets.UTF_8);
			exchange.getResponseHeaders().add("Content-Type", "application/json");
			exchange.sendResponseHeaders(200, bytes.length);
			try (OutputStream os = exchange.getResponseBody()) {
				os.write(bytes);
			}
		});
		server.createContext("/status/204", exchange -> {
			exchange.sendResponseHeaders(204, -1);
			exchange.close();
		});
		server.setExecutor(Executors.newCachedThreadPool());
		server.start();
		return echo;
	}

	private void handleEcho(HttpExchange exchange) throws IOException {
		byte[] body = exchange.getRequestBody().readAllBytes();
		lastMethod.set(exchange.getRequestMethod());
		lastBody.set(new String(body, StandardCharsets.UTF_8));
		lastQuery.set(exchange.getRequestURI().getRawQuery() == null ? "" : exchange.getRequestURI().getRawQuery());
		lastHeader.set(exchange.getRequestHeaders().getFirst("X-Test-Header") == null
				? ""
				: exchange.getRequestHeaders().getFirst("X-Test-Header"));
		String response = "{"
				+ "\"method\":\"" + lastMethod.get() + "\","
				+ "\"query\":\"" + lastQuery.get() + "\","
				+ "\"header\":\"" + lastHeader.get() + "\","
				+ "\"bodyLength\":" + body.length
				+ "}";
		byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
		exchange.getResponseHeaders().add("Content-Type", "application/json");
		exchange.getResponseHeaders().add("X-Echo", "1");
		exchange.sendResponseHeaders(200, bytes.length);
		try (OutputStream os = exchange.getResponseBody()) {
			os.write(bytes);
		}
	}

	public String baseUrl() {
		return "http://127.0.0.1:" + server.getAddress().getPort();
	}

	public String lastMethod() {
		return lastMethod.get();
	}

	public String lastBody() {
		return lastBody.get();
	}

	public String lastQuery() {
		return lastQuery.get();
	}

	@Override
	public void close() {
		server.stop(0);
	}
}
