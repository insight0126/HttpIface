package com.http.iface.importexport;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import com.http.iface.domain.BodyType;
import com.http.iface.domain.HttpMethod;
import com.http.iface.domain.KeyValuePair;
import com.http.iface.util.QueryUrlSync;
import com.http.iface.web.dto.RequestDto;

/**
 * Postman Collection v2.1 import / export (tolerant of unknown fields).
 */
public final class PostmanCollectionCodec {

	public static final String SCHEMA_V21 =
			"https://schema.getpostman.com/json/collection/v2.1.0/collection.json";

	private PostmanCollectionCodec() {
	}

	public static ImportedCollectionDraft importJson(ObjectMapper mapper, String content, String fileName) {
		JsonNode root;
		try {
			root = mapper.readTree(content);
		}
		catch (Exception ex) {
			throw new IllegalArgumentException("不是有效的 JSON：" + ex.getMessage());
		}
		if (root == null || !root.isObject()) {
			throw new IllegalArgumentException("Postman Collection 须为 JSON 对象");
		}
		ImportedCollectionDraft draft = new ImportedCollectionDraft();
		JsonNode info = root.get("info");
		String name = text(info, "name");
		if (name == null || name.isBlank()) {
			name = fileName != null && !fileName.isBlank() ? stripExt(fileName) : "Postman Import";
		}
		draft.setName(name);
		draft.setDescription(textOrEmpty(info, "description"));

		JsonNode items = root.get("item");
		if (items == null || !items.isArray() || items.isEmpty()) {
			throw new IllegalArgumentException("Postman Collection 缺少 item 请求列表");
		}
		walkItems(items, List.of(), draft);
		if (draft.getRequests().isEmpty()) {
			throw new IllegalArgumentException("Postman Collection 中没有可导入的请求");
		}
		return draft;
	}

	public static ObjectNode exportCollection(
			ObjectMapper mapper,
			String collectionName,
			String description,
			List<FolderExport> folders,
			List<RequestExport> requests) {
		ObjectNode root = mapper.createObjectNode();
		ObjectNode info = root.putObject("info");
		info.put("name", collectionName == null || collectionName.isBlank() ? "HttpIface Export" : collectionName);
		info.put("description", description == null ? "" : description);
		info.put("schema", SCHEMA_V21);

		ArrayNode items = root.putArray("item");
		Map<String, ArrayNode> folderArrays = new LinkedHashMap<>();
		for (FolderExport folder : folders) {
			ObjectNode folderNode = items.addObject();
			folderNode.put("name", folder.name());
			folderArrays.put(folder.name(), folderNode.putArray("item"));
		}

		for (RequestExport req : requests) {
			ObjectNode requestNode = toPostmanItem(mapper, req);
			if (req.folderName() != null && folderArrays.containsKey(req.folderName())) {
				folderArrays.get(req.folderName()).add(requestNode);
			}
			else {
				items.add(requestNode);
			}
		}
		return root;
	}

	private static void walkItems(JsonNode items, List<String> path, ImportedCollectionDraft draft) {
		for (JsonNode node : items) {
			if (node == null || !node.isObject()) {
				draft.warn("跳过非对象 item");
				continue;
			}
			String name = textOrEmpty(node, "name");
			if (node.has("item") && node.get("item").isArray()) {
				List<String> childPath = new ArrayList<>(path);
				childPath.add(name.isBlank() ? "Folder" : name);
				walkItems(node.get("item"), childPath, draft);
				continue;
			}
			if (!node.has("request")) {
				draft.warn("跳过无 request 的项: " + (name.isBlank() ? "(unnamed)" : name));
				continue;
			}
			try {
				RequestDto dto = parseRequest(node.get("request"), name, draft);
				String folderName = folderNameForPath(path);
				draft.getRequests().add(new ImportedRequestDraft(folderName, dto));
			}
			catch (RuntimeException ex) {
				draft.warn("跳过请求「" + name + "」: " + ex.getMessage());
			}
		}
	}

	/** One-level folders: join nested path with " / ". */
	private static String folderNameForPath(List<String> path) {
		if (path == null || path.isEmpty()) {
			return null;
		}
		return String.join(" / ", path);
	}

	private static RequestDto parseRequest(JsonNode request, String itemName, ImportedCollectionDraft draft) {
		RequestDto dto = new RequestDto();
		String methodText = text(request, "method");
		HttpMethod method = HttpMethod.GET;
		if (methodText != null && !methodText.isBlank()) {
			try {
				method = HttpMethod.valueOf(methodText.trim().toUpperCase(Locale.ROOT));
			}
			catch (IllegalArgumentException ex) {
				draft.warn("不支持的方法 " + methodText + "，按 GET 导入");
			}
		}
		dto.setMethod(method);

		String url = resolveUrl(request.get("url"));
		dto.setUrl(url == null ? "" : url);
		dto.setQuery(QueryUrlSync.parseQueryFromUrl(dto.getUrl()));

		List<KeyValuePair> headers = new ArrayList<>();
		JsonNode headerNode = request.get("header");
		if (headerNode != null && headerNode.isArray()) {
			for (JsonNode h : headerNode) {
				if (h == null || !h.isObject()) {
					continue;
				}
				boolean disabled = h.path("disabled").asBoolean(false);
				headers.add(KeyValuePair.of(textOrEmpty(h, "key"), textOrEmpty(h, "value"), !disabled));
			}
		}
		dto.setHeaders(headers);

		String name = itemName == null || itemName.isBlank()
				? method.name() + " " + dto.getUrl()
				: itemName;
		dto.setName(name);
		dto.setBody(parseBody(request.get("body"), draft));
		return dto;
	}

	private static RequestDto.BodyDto parseBody(JsonNode body, ImportedCollectionDraft draft) {
		RequestDto.BodyDto dto = new RequestDto.BodyDto();
		if (body == null || body.isNull() || !body.isObject()) {
			dto.setType(BodyType.NONE);
			return dto;
		}
		String mode = textOrEmpty(body, "mode").toLowerCase(Locale.ROOT);
		switch (mode) {
			case "raw" -> {
				dto.setType(BodyType.RAW);
				dto.setRaw(textOrEmpty(body, "raw"));
				String lang = text(body.path("options").path("raw"), "language");
				dto.setRawLanguage(lang == null || lang.isBlank() ? guessRawLanguage(dto.getRaw()) : lang);
			}
			case "urlencoded" -> {
				dto.setType(BodyType.URLENCODED);
				dto.setUrlencoded(parseKvArray(body.get("urlencoded")));
			}
			case "formdata" -> {
				dto.setType(BodyType.FORM_DATA);
				List<KeyValuePair> form = new ArrayList<>();
				JsonNode arr = body.get("formdata");
				if (arr != null && arr.isArray()) {
					for (JsonNode row : arr) {
						if (row == null || !row.isObject()) {
							continue;
						}
						String type = textOrEmpty(row, "type");
						if ("file".equalsIgnoreCase(type)) {
							draft.warn("form-data 文件字段暂不导入: " + textOrEmpty(row, "key"));
							continue;
						}
						boolean disabled = row.path("disabled").asBoolean(false);
						form.add(KeyValuePair.of(textOrEmpty(row, "key"), textOrEmpty(row, "value"), !disabled));
					}
				}
				dto.setFormData(form);
			}
			case "", "none" -> dto.setType(BodyType.NONE);
			default -> {
				draft.warn("暂不支持的 Body 模式: " + mode + "，按 none 导入");
				dto.setType(BodyType.NONE);
			}
		}
		return dto;
	}

	private static List<KeyValuePair> parseKvArray(JsonNode arr) {
		List<KeyValuePair> list = new ArrayList<>();
		if (arr == null || !arr.isArray()) {
			return list;
		}
		for (JsonNode row : arr) {
			if (row == null || !row.isObject()) {
				continue;
			}
			boolean disabled = row.path("disabled").asBoolean(false);
			list.add(KeyValuePair.of(textOrEmpty(row, "key"), textOrEmpty(row, "value"), !disabled));
		}
		return list;
	}

	private static String resolveUrl(JsonNode urlNode) {
		if (urlNode == null || urlNode.isNull()) {
			return "";
		}
		if (urlNode.isTextual()) {
			return urlNode.asString();
		}
		if (urlNode.isObject()) {
			String raw = text(urlNode, "raw");
			if (raw != null && !raw.isBlank()) {
				return raw;
			}
			StringBuilder sb = new StringBuilder();
			JsonNode protocol = urlNode.get("protocol");
			if (protocol != null && protocol.isTextual()) {
				sb.append(protocol.asString()).append("://");
			}
			JsonNode host = urlNode.get("host");
			if (host != null) {
				if (host.isArray()) {
					List<String> parts = new ArrayList<>();
					host.forEach(n -> parts.add(n.asString()));
					sb.append(String.join(".", parts));
				}
				else if (host.isTextual()) {
					sb.append(host.asString());
				}
			}
			JsonNode path = urlNode.get("path");
			if (path != null && path.isArray()) {
				for (JsonNode p : path) {
					sb.append('/').append(p.asString());
				}
			}
			JsonNode query = urlNode.get("query");
			if (query != null && query.isArray() && !query.isEmpty()) {
				sb.append('?');
				List<String> qs = new ArrayList<>();
				for (JsonNode q : query) {
					if (q != null && q.isObject() && !q.path("disabled").asBoolean(false)) {
						qs.add(textOrEmpty(q, "key") + "=" + textOrEmpty(q, "value"));
					}
				}
				sb.append(String.join("&", qs));
			}
			return sb.toString();
		}
		return "";
	}

	private static ObjectNode toPostmanItem(ObjectMapper mapper, RequestExport req) {
		ObjectNode item = mapper.createObjectNode();
		RequestDto dto = req.request();
		item.put("name", dto.getName() == null ? req.name() : dto.getName());
		ObjectNode request = item.putObject("request");
		request.put("method", dto.getMethod() == null ? "GET" : dto.getMethod().name());
		ArrayNode headers = request.putArray("header");
		if (dto.getHeaders() != null) {
			for (KeyValuePair h : dto.getHeaders()) {
				if (h.key() == null || h.key().isBlank()) {
					continue;
				}
				ObjectNode row = headers.addObject();
				row.put("key", h.key());
				row.put("value", h.value() == null ? "" : h.value());
				row.put("type", "text");
				if (!h.enabled()) {
					row.put("disabled", true);
				}
			}
		}
		request.put("url", dto.getUrl() == null ? "" : dto.getUrl());
		request.set("body", toPostmanBody(mapper, dto.getBody()));
		return item;
	}

	private static ObjectNode toPostmanBody(ObjectMapper mapper, RequestDto.BodyDto body) {
		ObjectNode node = mapper.createObjectNode();
		if (body == null || body.getType() == null || body.getType() == BodyType.NONE) {
			node.put("mode", "raw");
			node.put("raw", "");
			return node;
		}
		switch (body.getType()) {
			case RAW -> {
				node.put("mode", "raw");
				node.put("raw", body.getRaw() == null ? "" : body.getRaw());
				ObjectNode options = node.putObject("options").putObject("raw");
				options.put("language", body.getRawLanguage() == null ? "json" : body.getRawLanguage());
			}
			case URLENCODED -> {
				node.put("mode", "urlencoded");
				ArrayNode arr = node.putArray("urlencoded");
				appendKv(arr, body.getUrlencoded());
			}
			case FORM_DATA -> {
				node.put("mode", "formdata");
				ArrayNode arr = node.putArray("formdata");
				appendKv(arr, body.getFormData());
			}
			default -> {
				node.put("mode", "raw");
				node.put("raw", "");
			}
		}
		return node;
	}

	private static void appendKv(ArrayNode arr, List<KeyValuePair> pairs) {
		if (pairs == null) {
			return;
		}
		for (KeyValuePair p : pairs) {
			if (p.key() == null || p.key().isBlank()) {
				continue;
			}
			ObjectNode row = arr.addObject();
			row.put("key", p.key());
			row.put("value", p.value() == null ? "" : p.value());
			row.put("type", "text");
			if (!p.enabled()) {
				row.put("disabled", true);
			}
		}
	}

	private static String guessRawLanguage(String raw) {
		if (raw == null) {
			return "text";
		}
		String t = raw.trim();
		if (t.startsWith("{") || t.startsWith("[")) {
			return "json";
		}
		if (t.startsWith("<")) {
			return "xml";
		}
		return "text";
	}

	private static String text(JsonNode node, String field) {
		if (node == null || node.isNull() || !node.isObject()) {
			return null;
		}
		JsonNode v = node.get(field);
		return v == null || v.isNull() ? null : v.asString();
	}

	private static String textOrEmpty(JsonNode node, String field) {
		String v = text(node, field);
		return v == null ? "" : v;
	}

	private static String stripExt(String fileName) {
		String name = fileName.trim();
		int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
		if (slash >= 0) {
			name = name.substring(slash + 1);
		}
		int dot = name.lastIndexOf('.');
		if (dot > 0) {
			name = name.substring(0, dot);
		}
		return name.isBlank() ? "Postman Import" : name;
	}

	public record FolderExport(String name) {
	}

	public record RequestExport(String name, String folderName, RequestDto request) {
	}
}
