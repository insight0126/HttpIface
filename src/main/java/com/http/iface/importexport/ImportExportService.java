package com.http.iface.importexport;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import com.http.iface.service.CollectionService;
import com.http.iface.storage.CollectionEntity;
import com.http.iface.storage.FolderEntity;
import com.http.iface.storage.RequestItemEntity;
import com.http.iface.web.dto.RequestDto;

@Service
public class ImportExportService {

	public enum ImportFormat {
		AUTO,
		POSTMAN,
		IDEA_HTTP
	}

	private final CollectionService collectionService;
	private final ObjectMapper objectMapper;

	public ImportExportService(CollectionService collectionService, ObjectMapper objectMapper) {
		this.collectionService = collectionService;
		this.objectMapper = objectMapper;
	}

	@Transactional
	public ImportResult importContent(String format, String content, String fileName) {
		ImportFormat fmt = resolveFormat(format, content, fileName);
		ImportedCollectionDraft draft = switch (fmt) {
			case POSTMAN -> PostmanCollectionCodec.importJson(objectMapper, content, fileName);
			case IDEA_HTTP -> IdeaHttpClientParser.parse(content, fileName);
			default -> throw new IllegalArgumentException("无法识别导入格式，请指定 postman 或 idea-http");
		};

		CollectionEntity collection = collectionService.createCollection(draft.getName(), draft.getDescription());
		Map<String, Long> folderIds = new LinkedHashMap<>();
		for (ImportedRequestDraft item : draft.getRequests()) {
			String folderName = item.folderName();
			if (folderName != null && !folderName.isBlank() && !folderIds.containsKey(folderName)) {
				FolderEntity folder = collectionService.createFolder(collection.getId(), folderName);
				folderIds.put(folderName, folder.getId());
			}
		}

		int saved = 0;
		for (ImportedRequestDraft item : draft.getRequests()) {
			Long folderId = item.folderName() == null ? null : folderIds.get(item.folderName());
			RequestDto dto = item.request();
			collectionService.saveRequest(collection.getId(), null, dto, folderId);
			saved++;
		}

		return new ImportResult(
				collection.getId(),
				collection.getName(),
				fmt.name().toLowerCase(Locale.ROOT).replace('_', '-'),
				saved,
				folderIds.size(),
				List.copyOf(draft.getWarnings()));
	}

	@Transactional(readOnly = true)
	public ObjectNode exportPostman(Long collectionId) {
		CollectionEntity collection = collectionService.getCollection(collectionId);

		List<PostmanCollectionCodec.FolderExport> folders = new ArrayList<>();
		Map<Long, String> folderNames = new LinkedHashMap<>();
		for (FolderEntity folder : collectionService.listFolders(collectionId)) {
			folders.add(new PostmanCollectionCodec.FolderExport(folder.getName()));
			folderNames.put(folder.getId(), folder.getName());
		}

		List<PostmanCollectionCodec.RequestExport> requests = new ArrayList<>();
		for (RequestItemEntity entity : collectionService.listRequests(collectionId)) {
			RequestDto dto = collectionService.readRequestDto(entity);
			String folderName = entity.getFolderId() == null ? null : folderNames.get(entity.getFolderId());
			requests.add(new PostmanCollectionCodec.RequestExport(entity.getName(), folderName, dto));
		}

		return PostmanCollectionCodec.exportCollection(
				objectMapper,
				collection.getName(),
				collection.getDescription(),
				folders,
				requests);
	}

	static ImportFormat resolveFormat(String format, String content, String fileName) {
		if (format != null && !format.isBlank() && !"auto".equalsIgnoreCase(format.trim())) {
			String f = format.trim().toLowerCase(Locale.ROOT).replace('_', '-');
			return switch (f) {
				case "postman", "postman-v2.1", "collection" -> ImportFormat.POSTMAN;
				case "idea-http", "idea", "http", "intellij" -> ImportFormat.IDEA_HTTP;
				default -> throw new IllegalArgumentException("不支持的导入格式: " + format);
			};
		}
		String name = fileName == null ? "" : fileName.toLowerCase(Locale.ROOT);
		if (name.endsWith(".http")) {
			return ImportFormat.IDEA_HTTP;
		}
		String trimmed = content == null ? "" : content.stripLeading();
		if (trimmed.startsWith("{")) {
			return ImportFormat.POSTMAN;
		}
		if (looksLikeIdeaHttp(trimmed)) {
			return ImportFormat.IDEA_HTTP;
		}
		if (name.endsWith(".json")) {
			return ImportFormat.POSTMAN;
		}
		return ImportFormat.AUTO;
	}

	private static boolean looksLikeIdeaHttp(String content) {
		String[] lines = content.replace("\r\n", "\n").split("\n");
		for (String line : lines) {
			String t = line.trim();
			if (t.isEmpty() || t.startsWith("#") || t.startsWith("//") || t.startsWith("###")) {
				continue;
			}
			return t.matches("(?i)^(GET|POST|PUT|DELETE|PATCH|HEAD|OPTIONS)\\s+\\S+.*");
		}
		return false;
	}

	public record ImportResult(
			Long collectionId,
			String collectionName,
			String format,
			int requestCount,
			int folderCount,
			List<String> warnings) {
	}
}
