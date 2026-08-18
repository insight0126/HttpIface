package com.http.iface.http;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import jakarta.annotation.PreDestroy;

import org.apache.hc.client5.http.classic.methods.HttpDelete;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.classic.methods.HttpHead;
import org.apache.hc.client5.http.classic.methods.HttpOptions;
import org.apache.hc.client5.http.classic.methods.HttpPatch;
import org.apache.hc.client5.http.classic.methods.HttpPost;
import org.apache.hc.client5.http.classic.methods.HttpPut;
import org.apache.hc.client5.http.classic.methods.HttpUriRequestBase;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.entity.UrlEncodedFormEntity;
import org.apache.hc.client5.http.entity.mime.ByteArrayBody;
import org.apache.hc.client5.http.entity.mime.MultipartEntityBuilder;
import org.apache.hc.client5.http.entity.mime.StringBody;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.http.ClassicHttpResponse;
import org.apache.hc.core5.http.ContentType;
import org.apache.hc.core5.http.Header;
import org.apache.hc.core5.http.HttpEntity;
import org.apache.hc.core5.http.NameValuePair;
import org.apache.hc.core5.http.io.entity.StringEntity;
import org.apache.hc.core5.http.message.BasicNameValuePair;
import org.apache.hc.core5.util.Timeout;
import org.springframework.stereotype.Service;

import com.http.iface.domain.BodyType;
import com.http.iface.domain.HttpMethod;
import com.http.iface.domain.HttpRequestModel;
import com.http.iface.domain.HttpResponseModel;
import com.http.iface.domain.KeyValuePair;
import com.http.iface.domain.RequestBodyModel;
import com.http.iface.util.JsonFormatter;
import com.http.iface.util.QueryUrlSync;

/**
 * Apache HttpClient 5 based sender.
 */
@Service
public class ApacheHttpClientService implements HttpClientService {

	static final int MAX_BODY_BYTES = 20 * 1024 * 1024;
	static final int MAX_FILE_BYTES = 10 * 1024 * 1024;

	private final CloseableHttpClient httpClient;

	public ApacheHttpClientService() {
		RequestConfig requestConfig = RequestConfig.custom()
				.setConnectTimeout(Timeout.of(10, TimeUnit.SECONDS))
				.setConnectionRequestTimeout(Timeout.of(10, TimeUnit.SECONDS))
				.setResponseTimeout(Timeout.of(30, TimeUnit.SECONDS))
				.setRedirectsEnabled(true)
				.build();
		this.httpClient = HttpClients.custom()
				.setDefaultRequestConfig(requestConfig)
				.build();
	}

	ApacheHttpClientService(CloseableHttpClient httpClient) {
		this.httpClient = httpClient;
	}

	@PreDestroy
	void shutdown() {
		try {
			httpClient.close();
		}
		catch (IOException ignored) {
			// closing on shutdown
		}
	}

	@Override
	public HttpResponseModel execute(HttpRequestModel request) {
		long started = System.nanoTime();
		try {
			String url = request.url();
			if (request.query() != null && !request.enabledQuery().isEmpty()) {
				url = QueryUrlSync.applyQueryToUrl(request.url(), request.query());
			}
			if (url == null || url.isBlank()) {
				return HttpResponseModel.failure("URL 不能为空", elapsedMs(started));
			}
			URI uri = URI.create(url.trim());
			String scheme = uri.getScheme();
			if (scheme == null
					|| (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme))) {
				return HttpResponseModel.failure("仅支持 http/https URL", elapsedMs(started));
			}
			if (uri.getHost() == null || uri.getHost().isBlank()) {
				return HttpResponseModel.failure("URL 缺少主机名", elapsedMs(started));
			}
			HttpUriRequestBase httpRequest = createRequest(request.method(), uri);
			for (KeyValuePair header : request.enabledHeaders()) {
				httpRequest.addHeader(header.key(), header.value());
			}
			attachBody(httpRequest, request.method(), request.body());

			return httpClient.execute(httpRequest, response -> toModel(response, started));
		}
		catch (Exception ex) {
			return HttpResponseModel.failure(ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage(),
					elapsedMs(started));
		}
	}

	private static HttpUriRequestBase createRequest(HttpMethod method, URI uri) {
		return switch (method) {
			case GET -> new HttpGet(uri);
			case POST -> new HttpPost(uri);
			case PUT -> new HttpPut(uri);
			case DELETE -> new HttpDelete(uri);
			case PATCH -> new HttpPatch(uri);
			case HEAD -> new HttpHead(uri);
			case OPTIONS -> new HttpOptions(uri);
		};
	}

	private static void attachBody(HttpUriRequestBase httpRequest, HttpMethod method, RequestBodyModel body)
			throws IOException {
		if (body == null || body.type() == BodyType.NONE) {
			return;
		}
		if (method == HttpMethod.GET || method == HttpMethod.HEAD) {
			return;
		}
		switch (body.type()) {
			case RAW -> {
				ContentType contentType = resolveRawContentType(body.rawLanguage(), httpRequest);
				httpRequest.setEntity(new StringEntity(body.raw() == null ? "" : body.raw(), contentType));
			}
			case URLENCODED -> {
				List<NameValuePair> pairs = new ArrayList<>();
				for (KeyValuePair pair : body.enabledUrlencoded()) {
					pairs.add(new BasicNameValuePair(pair.key(), pair.value()));
				}
				httpRequest.setEntity(new UrlEncodedFormEntity(pairs, StandardCharsets.UTF_8));
			}
			case FORM_DATA -> {
				MultipartEntityBuilder builder = MultipartEntityBuilder.create();
				builder.setCharset(StandardCharsets.UTF_8);
				for (KeyValuePair pair : body.enabledFormData()) {
					if (pair.isFile()) {
						byte[] bytes = decodeBase64(pair.fileBase64());
						if (bytes.length > MAX_FILE_BYTES) {
							throw new IllegalArgumentException("文件超过 10MB 上限: " + pair.key());
						}
						String fileName = pair.fileName() == null || pair.fileName().isBlank()
								? "file"
								: pair.fileName();
						builder.addPart(pair.key(), new ByteArrayBody(bytes, ContentType.DEFAULT_BINARY, fileName));
					}
					else {
						builder.addPart(pair.key(),
								new StringBody(pair.value(), ContentType.TEXT_PLAIN.withCharset(StandardCharsets.UTF_8)));
					}
				}
				httpRequest.setEntity(builder.build());
			}
			case NONE -> {
				// no-op
			}
		}
	}

	private static ContentType resolveRawContentType(String language, HttpUriRequestBase request) {
		if (request.containsHeader("Content-Type")) {
			Header header = request.getFirstHeader("Content-Type");
			try {
				return ContentType.parse(header.getValue());
			}
			catch (Exception ex) {
				return ContentType.APPLICATION_JSON;
			}
		}
		String lang = language == null ? "json" : language.toLowerCase(Locale.ROOT);
		return switch (lang) {
			case "xml" -> ContentType.create("application/xml", StandardCharsets.UTF_8);
			case "html" -> ContentType.create("text/html", StandardCharsets.UTF_8);
			case "text" -> ContentType.create("text/plain", StandardCharsets.UTF_8);
			case "javascript" -> ContentType.create("application/javascript", StandardCharsets.UTF_8);
			default -> ContentType.APPLICATION_JSON;
		};
	}

	private static byte[] decodeBase64(String base64) {
		if (base64 == null || base64.isBlank()) {
			return new byte[0];
		}
		if (base64.length() > MAX_FILE_BYTES * 2) {
			throw new IllegalArgumentException("文件内容过大");
		}
		String payload = base64;
		int comma = base64.indexOf(',');
		if (base64.startsWith("data:") && comma > 0) {
			payload = base64.substring(comma + 1);
		}
		return Base64.getDecoder().decode(payload);
	}

	private static HttpResponseModel toModel(ClassicHttpResponse response, long started) throws IOException {
		Map<String, List<String>> headers = new LinkedHashMap<>();
		for (Header header : response.getHeaders()) {
			headers.computeIfAbsent(header.getName(), key -> new ArrayList<>()).add(header.getValue());
		}
		HttpEntity entity = response.getEntity();
		LimitedBytes limited = readLimited(entity, MAX_BODY_BYTES);
		Charset charset = StandardCharsets.UTF_8;
		if (entity != null && entity.getContentType() != null) {
			try {
				ContentType contentType = ContentType.parse(entity.getContentType());
				if (contentType.getCharset() != null) {
					charset = contentType.getCharset();
				}
			}
			catch (Exception ignored) {
				// keep UTF-8
			}
		}
		String body = new String(limited.bytes(), charset);
		String preview = JsonFormatter.prettyOrOriginal(body);
		String reason = response.getReasonPhrase() == null ? "" : response.getReasonPhrase();
		return new HttpResponseModel(
				response.getCode(),
				reason,
				headers,
				body,
				preview,
				elapsedMs(started),
				limited.totalBytes(),
				limited.truncated(),
				"");
	}

	static LimitedBytes readLimited(HttpEntity entity, int maxBytes) throws IOException {
		if (entity == null) {
			return new LimitedBytes(new byte[0], 0L, false);
		}
		try (InputStream in = entity.getContent()) {
			if (in == null) {
				return new LimitedBytes(new byte[0], 0L, false);
			}
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			byte[] buf = new byte[8192];
			long total = 0;
			boolean truncated = false;
			int n;
			while ((n = in.read(buf)) >= 0) {
				total += n;
				if (!truncated) {
					int remaining = maxBytes - out.size();
					if (n <= remaining) {
						out.write(buf, 0, n);
					}
					else {
						if (remaining > 0) {
							out.write(buf, 0, remaining);
						}
						truncated = true;
					}
				}
			}
			return new LimitedBytes(out.toByteArray(), total, truncated);
		}
	}

	record LimitedBytes(byte[] bytes, long totalBytes, boolean truncated) {
	}

	private static long elapsedMs(long startedNano) {
		return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedNano);
	}
}
