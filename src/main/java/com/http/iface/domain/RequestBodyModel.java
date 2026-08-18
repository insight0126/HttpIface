package com.http.iface.domain;

import java.util.ArrayList;
import java.util.List;

/**
 * Request body payload.
 */
public record RequestBodyModel(
		BodyType type,
		String raw,
		String rawLanguage,
		List<KeyValuePair> urlencoded,
		List<KeyValuePair> formData) {

	public RequestBodyModel {
		if (type == null) {
			type = BodyType.NONE;
		}
		if (raw == null) {
			raw = "";
		}
		if (rawLanguage == null || rawLanguage.isBlank()) {
			rawLanguage = "json";
		}
		urlencoded = urlencoded == null ? List.of() : List.copyOf(urlencoded);
		formData = formData == null ? List.of() : List.copyOf(formData);
	}

	public static RequestBodyModel none() {
		return new RequestBodyModel(BodyType.NONE, "", "json", List.of(), List.of());
	}

	public List<KeyValuePair> enabledUrlencoded() {
		return filterEnabled(urlencoded);
	}

	public List<KeyValuePair> enabledFormData() {
		return filterEnabled(formData);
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
