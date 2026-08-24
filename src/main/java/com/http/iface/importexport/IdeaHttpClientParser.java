package com.http.iface.importexport;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.http.iface.domain.BodyType;
import com.http.iface.domain.HttpMethod;
import com.http.iface.domain.KeyValuePair;
import com.http.iface.util.QueryUrlSync;
import com.http.iface.web.dto.RequestDto;

/**
 * Parses IntelliJ IDEA HTTP Client {@code .http} files (one or more requests).
 */
public final class IdeaHttpClientParser {

	private static final Pattern REQUEST_LINE = Pattern.compile(
			"^(GET|POST|PUT|DELETE|PATCH|HEAD|OPTIONS)\\s+(\\S+)(?:\\s+HTTP/\\d(?:\\.\\d)?)?\\s*$",
			Pattern.CASE_INSENSITIVE);
	private static final Pattern HEADER_LINE = Pattern.compile("^([^\\s:]+)\\s*:\\s*(.*)$");

	private IdeaHttpClientParser() {
	}

	public static ImportedCollectionDraft parse(String content, String fileName) {
		if (content == null || content.isBlank()) {
			throw new IllegalArgumentException("导入内容为空");
		}
		ImportedCollectionDraft draft = new ImportedCollectionDraft();
		draft.setName(collectionNameFromFile(fileName));
		draft.setDescription("Imported from IntelliJ HTTP Client");

		List<Block> blocks = splitBlocks(content);
		int index = 1;
		for (Block block : blocks) {
			RequestDto dto = parseBlock(block, index, draft);
			if (dto != null) {
				draft.getRequests().add(new ImportedRequestDraft(null, dto));
				index++;
			}
		}
		if (draft.getRequests().isEmpty()) {
			throw new IllegalArgumentException("未识别到有效的 HTTP 请求（IDEA .http 格式）");
		}
		return draft;
	}

	private static String collectionNameFromFile(String fileName) {
		if (fileName == null || fileName.isBlank()) {
			return "IDEA HTTP Import";
		}
		String name = fileName.trim();
		int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
		if (slash >= 0) {
			name = name.substring(slash + 1);
		}
		if (name.toLowerCase(Locale.ROOT).endsWith(".http")) {
			name = name.substring(0, name.length() - 5);
		}
		return name.isBlank() ? "IDEA HTTP Import" : name;
	}

	private static List<Block> splitBlocks(String content) {
		String[] lines = content.replace("\r\n", "\n").replace('\r', '\n').split("\n", -1);
		List<Block> blocks = new ArrayList<>();
		Block current = new Block();
		for (String line : lines) {
			if (line.startsWith("###")) {
				if (!current.isEmpty()) {
					blocks.add(current);
				}
				current = new Block();
				String title = line.substring(3).trim();
				if (!title.isEmpty()) {
					current.name = title;
				}
				continue;
			}
			current.lines.add(line);
		}
		if (!current.isEmpty()) {
			blocks.add(current);
		}
		return blocks;
	}

	private static RequestDto parseBlock(Block block, int index, ImportedCollectionDraft draft) {
		List<String> meaningful = new ArrayList<>();
		for (String line : block.lines) {
			String trimmed = line.trim();
			if (trimmed.isEmpty()) {
				meaningful.add("");
				continue;
			}
			if (trimmed.startsWith("#") || trimmed.startsWith("//")) {
				continue;
			}
			meaningful.add(line);
		}
		while (!meaningful.isEmpty() && meaningful.getFirst().isBlank()) {
			meaningful.removeFirst();
		}
		while (!meaningful.isEmpty() && meaningful.getLast().isBlank()) {
			meaningful.removeLast();
		}
		if (meaningful.isEmpty()) {
			return null;
		}

		int requestLineIdx = -1;
		Matcher requestMatcher = null;
		for (int i = 0; i < meaningful.size(); i++) {
			String line = meaningful.get(i).trim();
			Matcher m = REQUEST_LINE.matcher(line);
			if (m.matches()) {
				requestLineIdx = i;
				requestMatcher = m;
				break;
			}
		}
		if (requestLineIdx < 0 || requestMatcher == null) {
			draft.warn("跳过无法识别请求行的片段 #" + index);
			return null;
		}

		HttpMethod method = HttpMethod.valueOf(requestMatcher.group(1).toUpperCase(Locale.ROOT));
		String url = requestMatcher.group(2).trim();

		List<KeyValuePair> headers = new ArrayList<>();
		int i = requestLineIdx + 1;
		for (; i < meaningful.size(); i++) {
			String line = meaningful.get(i);
			if (line.isBlank()) {
				i++;
				break;
			}
			Matcher hm = HEADER_LINE.matcher(line.trim());
			if (!hm.matches()) {
				draft.warn("请求 #" + index + " 无法解析头行，已忽略: " + line.trim());
				continue;
			}
			headers.add(KeyValuePair.of(hm.group(1), hm.group(2), true));
		}

		StringBuilder body = new StringBuilder();
		for (; i < meaningful.size(); i++) {
			if (!body.isEmpty()) {
				body.append('\n');
			}
			body.append(meaningful.get(i));
		}
		String rawBody = body.toString();

		RequestDto dto = new RequestDto();
		dto.setMethod(method);
		dto.setUrl(url);
		dto.setHeaders(headers);
		dto.setQuery(QueryUrlSync.parseQueryFromUrl(url));
		dto.setName(resolveName(block.name, method, url, index));

		RequestDto.BodyDto bodyDto = new RequestDto.BodyDto();
		if (rawBody.isBlank()) {
			bodyDto.setType(BodyType.NONE);
		}
		else {
			bodyDto.setType(BodyType.RAW);
			bodyDto.setRaw(rawBody);
			bodyDto.setRawLanguage(guessLanguage(headers, rawBody));
		}
		dto.setBody(bodyDto);
		return dto;
	}

	private static String resolveName(String blockName, HttpMethod method, String url, int index) {
		if (blockName != null && !blockName.isBlank()) {
			return blockName.trim();
		}
		String path = url;
		try {
			URI uri = URI.create(url.contains("://") ? url : "http://placeholder" + (url.startsWith("/") ? url : "/" + url));
			if (uri.getPath() != null && !uri.getPath().isBlank() && !"/".equals(uri.getPath())) {
				path = uri.getPath();
			}
		}
		catch (IllegalArgumentException ignored) {
			// keep raw url
		}
		String shortPath = path.length() > 48 ? path.substring(0, 45) + "…" : path;
		return method.name() + " " + shortPath;
	}

	private static String guessLanguage(List<KeyValuePair> headers, String rawBody) {
		for (KeyValuePair h : headers) {
			if ("content-type".equalsIgnoreCase(h.key())) {
				String v = h.value().toLowerCase(Locale.ROOT);
				if (v.contains("xml")) {
					return "xml";
				}
				if (v.contains("javascript")) {
					return "javascript";
				}
				if (v.contains("html")) {
					return "html";
				}
				if (v.contains("json")) {
					return "json";
				}
			}
		}
		String trimmed = rawBody.trim();
		if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
			return "json";
		}
		if (trimmed.startsWith("<")) {
			return "xml";
		}
		return "text";
	}

	private static final class Block {
		private String name;
		private final List<String> lines = new ArrayList<>();

		private boolean isEmpty() {
			for (String line : lines) {
				String t = line.trim();
				if (!t.isEmpty() && !t.startsWith("#") && !t.startsWith("//") && !t.startsWith("###")) {
					return false;
				}
			}
			return name == null || name.isBlank();
		}
	}
}
