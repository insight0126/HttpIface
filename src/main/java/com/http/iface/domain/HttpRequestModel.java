package com.http.iface.domain;

import java.util.ArrayList;
import java.util.List;

/**
 * Editable HTTP request model (in-memory / API DTO source).
 */
public record HttpRequestModel(
		String name,
		HttpMethod method,
		String url,
		List<KeyValuePair> headers,
		List<KeyValuePair> query,
		RequestBodyModel body) {

	public HttpRequestModel {
		if (name == null) {
			name = "";
		}
		if (method == null) {
			method = HttpMethod.GET;
		}
		if (url == null) {
			url = "";
		}
		headers = headers == null ? List.of() : List.copyOf(headers);
		query = query == null ? List.of() : List.copyOf(query);
		if (body == null) {
			body = RequestBodyModel.none();
		}
	}

	public List<KeyValuePair> enabledHeaders() {
		return filterEnabled(headers);
	}

	public List<KeyValuePair> enabledQuery() {
		return filterEnabled(query);
	}

	private static List<KeyValuePair> filterEnabled(List<KeyValuePair> pairs) {
		List<KeyValuePair> result = new ArrayList<>();
		for (KeyValuePair pair : pairs) {
			if (pair != null && pair.enabled() && pair.key() != null && !pair.key().isBlank()) {
				result.add(pair);
			}
		}
		return result;
	}
}
