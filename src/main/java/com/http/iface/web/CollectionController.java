package com.http.iface.web;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.http.iface.service.CollectionService;
import com.http.iface.storage.CollectionEntity;
import com.http.iface.storage.FolderEntity;
import com.http.iface.storage.RequestItemEntity;
import com.http.iface.util.QueryUrlSync;
import com.http.iface.web.dto.RequestDto;

@RestController
@RequestMapping("/api/collections")
public class CollectionController {

	private final CollectionService collectionService;

	public CollectionController(CollectionService collectionService) {
		this.collectionService = collectionService;
	}

	@GetMapping
	public List<CollectionEntity> list() {
		return collectionService.listCollections();
	}

	@PostMapping
	public CollectionEntity create(@RequestBody(required = false) Map<String, String> body) {
		if (body == null) {
			body = Map.of();
		}
		return collectionService.createCollection(body.get("name"), body.get("description"));
	}

	@PutMapping("/{id}")
	public CollectionEntity update(@PathVariable Long id, @RequestBody Map<String, String> body) {
		return collectionService.renameCollection(id, body.get("name"), body.get("description"));
	}

	@DeleteMapping("/{id}")
	public Map<String, Boolean> delete(@PathVariable Long id) {
		collectionService.deleteCollection(id);
		return Map.of("ok", true);
	}

	@GetMapping("/{id}/folders")
	public List<Map<String, Object>> listFolders(@PathVariable Long id) {
		return collectionService.listFolders(id).stream().map(collectionService::folderSummary).toList();
	}

	@PostMapping("/{id}/folders")
	public Map<String, Object> createFolder(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
		if (body == null) {
			body = Map.of();
		}
		FolderEntity saved = collectionService.createFolder(id, body.get("name"));
		return collectionService.folderSummary(saved);
	}

	@PutMapping("/folders/{folderId}")
	public Map<String, Object> renameFolder(@PathVariable Long folderId, @RequestBody Map<String, String> body) {
		FolderEntity saved = collectionService.renameFolder(folderId, body.get("name"));
		return collectionService.folderSummary(saved);
	}

	@DeleteMapping("/folders/{folderId}")
	public Map<String, Boolean> deleteFolder(@PathVariable Long folderId) {
		collectionService.deleteFolder(folderId);
		return Map.of("ok", true);
	}

	@GetMapping("/{id}/requests")
	public List<Map<String, Object>> listRequests(@PathVariable Long id) {
		return collectionService.listRequests(id).stream().map(collectionService::requestSummary).toList();
	}

	@GetMapping("/requests/{requestId}")
	public Map<String, Object> getRequest(@PathVariable Long requestId) {
		RequestItemEntity entity = collectionService.getRequest(requestId);
		RequestDto dto = collectionService.readRequestDto(entity);
		Map<String, Object> body = new java.util.HashMap<>();
		body.put("id", entity.getId());
		body.put("collectionId", entity.getCollectionId());
		body.put("folderId", entity.getFolderId());
		body.put("name", entity.getName());
		body.put("request", dto);
		return body;
	}

	@PostMapping("/{id}/requests")
	public Map<String, Object> createRequest(
			@PathVariable Long id,
			@RequestParam(required = false) Long folderId,
			@RequestBody RequestDto dto) {
		RequestItemEntity saved = collectionService.saveRequest(id, null, dto, normalizeFolderId(folderId));
		return collectionService.requestSummary(saved);
	}

	@PutMapping("/{collectionId}/requests/{requestId}")
	public Map<String, Object> updateRequest(
			@PathVariable Long collectionId,
			@PathVariable Long requestId,
			@RequestParam(required = false) Long folderId,
			@RequestBody RequestDto dto) {
		Long targetFolderId = folderId != null
				? normalizeFolderId(folderId)
				: collectionService.getRequest(requestId).getFolderId();
		RequestItemEntity saved = collectionService.saveRequest(collectionId, requestId, dto, targetFolderId);
		return collectionService.requestSummary(saved);
	}

	/** folderId=0 表示集合根下；null 表示未指定 */
	private static Long normalizeFolderId(Long folderId) {
		if (folderId == null || folderId == 0L) {
			return null;
		}
		return folderId;
	}

	@DeleteMapping("/requests/{requestId}")
	public Map<String, Boolean> deleteRequest(@PathVariable Long requestId) {
		collectionService.deleteRequest(requestId);
		return Map.of("ok", true);
	}

	@PostMapping("/utils/sync-query")
	public Map<String, Object> syncQuery(@RequestBody Map<String, Object> body) {
		String direction = String.valueOf(body.getOrDefault("direction", "url-to-table"));
		String url = String.valueOf(body.getOrDefault("url", ""));
		Object raw = body.getOrDefault("query", List.of());
		if (!(raw instanceof List<?> rawList)) {
			throw new IllegalArgumentException("query 必须是数组");
		}
		List<com.http.iface.domain.KeyValuePair> query = new java.util.ArrayList<>();
		for (Object item : rawList) {
			if (!(item instanceof Map<?, ?> row)) {
				continue;
			}
			Object key = row.get("key");
			Object value = row.get("value");
			Object enabled = row.get("enabled");
			query.add(com.http.iface.domain.KeyValuePair.of(
					key == null ? "" : String.valueOf(key),
					value == null ? "" : String.valueOf(value),
					enabled == null || Boolean.parseBoolean(String.valueOf(enabled))));
		}
		if ("table-to-url".equals(direction)) {
			return Map.of("url", QueryUrlSync.applyQueryToUrl(url, query), "query", query);
		}
		return Map.of("url", url, "query", QueryUrlSync.parseQueryFromUrl(url));
	}
}
