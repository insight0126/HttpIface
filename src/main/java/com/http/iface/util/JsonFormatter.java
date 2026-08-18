package com.http.iface.util;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Pretty-print JSON response bodies when possible.
 */
public final class JsonFormatter {

	private static final ObjectMapper MAPPER = JsonMapper.builder()
			.enable(SerializationFeature.INDENT_OUTPUT)
			.build();

	private JsonFormatter() {
	}

	public static String prettyOrOriginal(String raw) {
		if (raw == null || raw.isBlank()) {
			return raw == null ? "" : raw;
		}
		String trimmed = raw.trim();
		if (!(trimmed.startsWith("{") || trimmed.startsWith("["))) {
			return raw;
		}
		try {
			JsonNode node = MAPPER.readTree(trimmed);
			return MAPPER.writeValueAsString(node);
		}
		catch (Exception ex) {
			return raw;
		}
	}
}
