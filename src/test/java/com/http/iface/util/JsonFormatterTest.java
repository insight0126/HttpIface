package com.http.iface.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class JsonFormatterTest {

	@Test
	void prettyPrintsJson() {
		String pretty = JsonFormatter.prettyOrOriginal("{\"a\":1,\"b\":[2,3]}");
		assertTrue(pretty.contains("\n"));
		assertTrue(pretty.contains("\"a\""));
	}

	@Test
	void keepsNonJson() {
		assertEquals("not-json", JsonFormatter.prettyOrOriginal("not-json"));
	}
}
