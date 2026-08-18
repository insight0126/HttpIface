package com.http.iface.domain;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * HTTP response returned by the client layer.
 */
public record HttpResponseModel(
		int statusCode,
		String statusText,
		Map<String, List<String>> headers,
		String body,
		String bodyPreview,
		long elapsedMs,
		long sizeBytes,
		boolean truncated,
		String errorMessage) {

	public HttpResponseModel {
		if (statusText == null) {
			statusText = "";
		}
		headers = headers == null ? Map.of() : Map.copyOf(new LinkedHashMap<>(headers));
		if (body == null) {
			body = "";
		}
		if (bodyPreview == null) {
			bodyPreview = body;
		}
		if (errorMessage == null) {
			errorMessage = "";
		}
	}

	public static HttpResponseModel failure(String message, long elapsedMs) {
		return new HttpResponseModel(0, "", Map.of(), "", "", elapsedMs, 0L, false, message);
	}

	public boolean isSuccessTransport() {
		return errorMessage == null || errorMessage.isBlank();
	}
}
