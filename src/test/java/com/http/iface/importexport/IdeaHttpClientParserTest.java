package com.http.iface.importexport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.http.iface.domain.BodyType;
import com.http.iface.domain.HttpMethod;

class IdeaHttpClientParserTest {

	@Test
	void parseSinglePutWithJsonBody() {
		String content = """
				PUT http://10.20.108.45:8903/v1/api/manager/user-ip-auth
				Authorization: vmZPIqEw9rQPNwNq6ChueUBxPdV7kxIr0BAHVH73MIY=
				Content-Type: application/json

				[
				  {
				    "ip": "10.99.99.109",
				    "loginName": "lakefsuser"
				  }
				]
				""";
		ImportedCollectionDraft draft = IdeaHttpClientParser.parse(content, "user-ip-auth.http");
		assertEquals("user-ip-auth", draft.getName());
		assertEquals(1, draft.getRequests().size());
		var req = draft.getRequests().getFirst().request();
		assertEquals(HttpMethod.PUT, req.getMethod());
		assertEquals("http://10.20.108.45:8903/v1/api/manager/user-ip-auth", req.getUrl());
		assertEquals(2, req.getHeaders().size());
		assertEquals(BodyType.RAW, req.getBody().getType());
		assertEquals("json", req.getBody().getRawLanguage());
		assertTrue(req.getBody().getRaw().contains("lakefsuser"));
		assertTrue(req.getHeaders().stream().anyMatch(h ->
				"Authorization".equals(h.key()) && h.value().startsWith("vmZPIqEw")));
	}

	@Test
	void parseMultipleRequestsSeparatedByHash() {
		String content = """
				### List
				GET https://example.com/users

				### Create
				POST https://example.com/users
				Content-Type: application/json

				{"name":"a"}
				""";
		ImportedCollectionDraft draft = IdeaHttpClientParser.parse(content, "demo.http");
		assertEquals(2, draft.getRequests().size());
		assertEquals("List", draft.getRequests().get(0).request().getName());
		assertEquals(HttpMethod.GET, draft.getRequests().get(0).request().getMethod());
		assertEquals("Create", draft.getRequests().get(1).request().getName());
		assertEquals(HttpMethod.POST, draft.getRequests().get(1).request().getMethod());
		assertNotNull(draft.getRequests().get(1).request().getBody().getRaw());
		assertFalse(draft.getRequests().get(1).request().getBody().getRaw().isBlank());
	}
}
