package com.http.iface.web;

import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import tools.jackson.databind.node.ObjectNode;

import com.http.iface.importexport.ImportExportService;
import com.http.iface.importexport.ImportExportService.ImportResult;

@RestController
@RequestMapping("/api/import-export")
public class ImportExportController {

	private final ImportExportService importExportService;

	public ImportExportController(ImportExportService importExportService) {
		this.importExportService = importExportService;
	}

	@PostMapping("/import")
	public Map<String, Object> importCollection(@RequestBody ImportRequest body) {
		if (body == null || body.content() == null || body.content().isBlank()) {
			throw new IllegalArgumentException("导入内容不能为空");
		}
		ImportResult result = importExportService.importContent(
				body.format(),
				body.content(),
				body.fileName());
		return Map.of(
				"collectionId", result.collectionId(),
				"collectionName", result.collectionName(),
				"format", result.format(),
				"requestCount", result.requestCount(),
				"folderCount", result.folderCount(),
				"warnings", result.warnings());
	}

	@GetMapping("/collections/{id}/export")
	public ResponseEntity<ObjectNode> exportCollection(
			@PathVariable Long id,
			@RequestParam(defaultValue = "postman") String format) {
		if (!"postman".equalsIgnoreCase(format.trim())) {
			throw new IllegalArgumentException("当前仅支持导出 postman（Collection v2.1）");
		}
		ObjectNode json = importExportService.exportPostman(id);
		String fileName = sanitizeFileName(json.path("info").path("name").asString("collection")) + ".postman_collection.json";
		return ResponseEntity.ok()
				.header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
				.contentType(MediaType.APPLICATION_JSON)
				.body(json);
	}

	private static String sanitizeFileName(String name) {
		String cleaned = name.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
		return cleaned.isBlank() ? "collection" : cleaned;
	}

	public record ImportRequest(String format, String content, String fileName) {
	}
}
