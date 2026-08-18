package com.http.iface.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.http.iface.domain.KeyValuePair;

class QueryUrlSyncTest {

	@Test
	void parseQueryFromUrl() {
		List<KeyValuePair> pairs = QueryUrlSync.parseQueryFromUrl("https://example.com/api?a=1&b=hello%20world");
		assertEquals(2, pairs.size());
		assertEquals("a", pairs.get(0).key());
		assertEquals("1", pairs.get(0).value());
		assertEquals("b", pairs.get(1).key());
		assertEquals("hello world", pairs.get(1).value());
	}

	@Test
	void applyQueryToUrl() {
		String url = QueryUrlSync.applyQueryToUrl(
				"https://example.com/path?old=1#frag",
				List.of(
						KeyValuePair.of("a", "1", true),
						KeyValuePair.of("b", "x y", true),
						KeyValuePair.of("c", "skip", false)));
		assertTrue(url.startsWith("https://example.com/path?"));
		assertTrue(url.contains("a=1"));
		assertTrue(url.contains("b=x+y") || url.contains("b=x%20y"));
		assertTrue(url.endsWith("#frag"));
		assertTrue(!url.contains("old="));
	}
}
