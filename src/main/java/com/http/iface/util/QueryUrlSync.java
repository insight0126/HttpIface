package com.http.iface.util;

import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

import com.http.iface.domain.KeyValuePair;

/**
 * Bidirectional sync between URL query string and table rows.
 */
public final class QueryUrlSync {

	private QueryUrlSync() {
	}

	public static List<KeyValuePair> parseQueryFromUrl(String url) {
		String query = extractQuery(url);
		if (query == null || query.isBlank()) {
			return List.of();
		}
		List<KeyValuePair> pairs = new ArrayList<>();
		for (String part : query.split("&")) {
			if (part.isBlank()) {
				continue;
			}
			int idx = part.indexOf('=');
			String rawKey = idx >= 0 ? part.substring(0, idx) : part;
			String rawValue = idx >= 0 ? part.substring(idx + 1) : "";
			pairs.add(KeyValuePair.of(decode(rawKey), decode(rawValue), true));
		}
		return pairs;
	}

	public static String applyQueryToUrl(String url, List<KeyValuePair> query) {
		String base = stripQueryAndFragment(url);
		String fragment = extractFragment(url);
		List<KeyValuePair> enabled = enabledPairs(query);
		if (enabled.isEmpty()) {
			return base + fragment;
		}
		StringJoiner joiner = new StringJoiner("&");
		for (KeyValuePair pair : enabled) {
			joiner.add(encode(pair.key()) + "=" + encode(pair.value()));
		}
		return base + "?" + joiner + fragment;
	}

	/**
	 * Merge: table rows win for same keys that exist in table; URL-only params kept if not overridden.
	 * For MVP UX we treat the table as source of truth when applying to URL,
	 * and URL as source of truth when parsing into table.
	 */
	public static String encode(String value) {
		return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
	}

	public static String decode(String value) {
		return URLDecoder.decode(value == null ? "" : value, StandardCharsets.UTF_8);
	}

	private static List<KeyValuePair> enabledPairs(List<KeyValuePair> query) {
		if (query == null) {
			return List.of();
		}
		List<KeyValuePair> result = new ArrayList<>();
		for (KeyValuePair pair : query) {
			if (pair != null && pair.enabled() && pair.key() != null && !pair.key().isBlank()) {
				result.add(pair);
			}
		}
		return result;
	}

	private static String extractQuery(String url) {
		if (url == null || url.isBlank()) {
			return null;
		}
		try {
			URI uri = URI.create(url.trim());
			return uri.getRawQuery();
		}
		catch (IllegalArgumentException ex) {
			int q = url.indexOf('?');
			if (q < 0) {
				return null;
			}
			int hash = url.indexOf('#', q);
			return hash >= 0 ? url.substring(q + 1, hash) : url.substring(q + 1);
		}
	}

	private static String extractFragment(String url) {
		if (url == null) {
			return "";
		}
		int hash = url.indexOf('#');
		return hash >= 0 ? url.substring(hash) : "";
	}

	private static String stripQueryAndFragment(String url) {
		if (url == null) {
			return "";
		}
		String trimmed = url.trim();
		int q = trimmed.indexOf('?');
		int hash = trimmed.indexOf('#');
		if (q < 0 && hash < 0) {
			return trimmed;
		}
		if (q >= 0) {
			return trimmed.substring(0, q);
		}
		return trimmed.substring(0, hash);
	}

	/** Useful for tests / debugging: flatten enabled query to map (last wins). */
	public static Map<String, String> toMap(List<KeyValuePair> query) {
		Map<String, String> map = new LinkedHashMap<>();
		for (KeyValuePair pair : enabledPairs(query)) {
			map.put(pair.key(), pair.value());
		}
		return map;
	}
}
