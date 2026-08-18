package com.http.iface.domain;

/**
 * Key/value row used by headers, query and form fields.
 */
public record KeyValuePair(
		String key,
		String value,
		boolean enabled,
		String type,
		String fileName,
		String fileBase64) {

	public KeyValuePair {
		if (key == null) {
			key = "";
		}
		if (value == null) {
			value = "";
		}
		if (type == null || type.isBlank()) {
			type = "text";
		}
	}

	public static KeyValuePair of(String key, String value, boolean enabled) {
		return new KeyValuePair(key, value, enabled, "text", null, null);
	}

	public boolean isFile() {
		return "file".equalsIgnoreCase(type);
	}
}
