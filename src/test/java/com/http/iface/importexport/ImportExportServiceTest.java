package com.http.iface.importexport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import com.http.iface.domain.BodyType;
import com.http.iface.domain.HttpMethod;
import com.http.iface.service.CollectionService;
import com.http.iface.web.dto.RequestDto;

@SpringBootTest
@Transactional
class ImportExportServiceTest {

	@Autowired
	private ImportExportService importExportService;

	@Autowired
	private CollectionService collectionService;

	@Autowired
	private ObjectMapper objectMapper;

	@Test
	void importIdeaHttpAndExportPostman() {
		String http = """
				### Auth
				PUT http://10.20.108.45:8903/v1/api/manager/user-ip-auth
				Authorization: token-demo
				Content-Type: application/json

				[{"ip":"10.99.99.109"}]
				""";
		var imported = importExportService.importContent("idea-http", http, "auth.http");
		assertEquals(1, imported.requestCount());
		assertEquals("auth", imported.collectionName());

		ObjectNode exported = importExportService.exportPostman(imported.collectionId());
		assertEquals("auth", exported.path("info").path("name").asString());
		assertEquals(1, exported.path("item").size());
		assertEquals("PUT", exported.path("item").path(0).path("request").path("method").asString());
	}

	@Test
	void importPostmanWithFolder() {
		String json = """
				{
				  "info": {
				    "name": "Demo API",
				    "schema": "https://schema.getpostman.com/json/collection/v2.1.0/collection.json"
				  },
				  "item": [
				    {
				      "name": "Users",
				      "item": [
				        {
				          "name": "List",
				          "request": {
				            "method": "GET",
				            "header": [],
				            "url": "https://example.com/users"
				          }
				        }
				      ]
				    },
				    {
				      "name": "Health",
				      "request": {
				        "method": "GET",
				        "header": [{"key":"X-Trace","value":"1"}],
				        "url": "https://example.com/health",
				        "body": {"mode":"raw","raw":""}
				      }
				    }
				  ]
				}
				""";
		var imported = importExportService.importContent("postman", json, "demo.json");
		assertEquals(2, imported.requestCount());
		assertEquals(1, imported.folderCount());
		assertEquals("Demo API", imported.collectionName());

		var requests = collectionService.listRequests(imported.collectionId());
		assertEquals(2, requests.size());
		boolean hasFoldered = requests.stream().anyMatch(r -> r.getFolderId() != null);
		boolean hasRoot = requests.stream().anyMatch(r -> r.getFolderId() == null);
		assertTrue(hasFoldered);
		assertTrue(hasRoot);
	}

	@Test
	void postmanCodecRoundTripBody() {
		String json = """
				{
				  "info": {"name":"Body","schema":"https://schema.getpostman.com/json/collection/v2.1.0/collection.json"},
				  "item": [{
				    "name": "Create",
				    "request": {
				      "method": "POST",
				      "header": [{"key":"Content-Type","value":"application/json"}],
				      "url": {"raw":"https://example.com/items","host":["example","com"],"path":["items"]},
				      "body": {
				        "mode": "raw",
				        "raw": "{\\"a\\":1}",
				        "options": {"raw": {"language": "json"}}
				      }
				    }
				  }]
				}
				""";
		ImportedCollectionDraft draft = PostmanCollectionCodec.importJson(objectMapper, json, "body.json");
		RequestDto dto = draft.getRequests().getFirst().request();
		assertEquals(HttpMethod.POST, dto.getMethod());
		assertEquals("https://example.com/items", dto.getUrl());
		assertEquals(BodyType.RAW, dto.getBody().getType());
		assertEquals("json", dto.getBody().getRawLanguage());
		assertNull(draft.getRequests().getFirst().folderName());
	}
}
