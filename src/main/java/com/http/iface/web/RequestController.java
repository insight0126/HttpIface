package com.http.iface.web;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.http.iface.service.RequestExecutionService;
import com.http.iface.storage.HistoryEntity;
import com.http.iface.web.dto.RequestDto;
import com.http.iface.web.dto.ResponseDto;

@RestController
@RequestMapping("/api")
public class RequestController {

	private final RequestExecutionService requestExecutionService;

	public RequestController(RequestExecutionService requestExecutionService) {
		this.requestExecutionService = requestExecutionService;
	}

	@PostMapping("/http/send")
	public ResponseDto send(
			@RequestBody RequestDto dto,
			@RequestParam(defaultValue = "true") boolean saveHistory) {
		return requestExecutionService.send(dto, saveHistory);
	}

	@GetMapping("/history")
	public List<Map<String, Object>> listHistory() {
		return requestExecutionService.listHistory().stream().map(this::summary).toList();
	}

	@GetMapping("/history/{id}")
	public Map<String, Object> getHistory(@PathVariable Long id) {
		HistoryEntity entity = requestExecutionService.getHistory(id);
		return Map.of(
				"id", entity.getId(),
				"summary", summary(entity),
				"request", requestExecutionService.readHistoryRequest(entity),
				"response", requestExecutionService.readHistoryResponse(entity));
	}

	@DeleteMapping("/history")
	public Map<String, Boolean> clearHistory() {
		requestExecutionService.clearHistory();
		return Map.of("ok", true);
	}

	private Map<String, Object> summary(HistoryEntity entity) {
		return Map.of(
				"id", entity.getId(),
				"method", entity.getMethod(),
				"url", entity.getUrl(),
				"statusCode", entity.getStatusCode(),
				"elapsedMs", entity.getElapsedMs(),
				"sizeBytes", entity.getSizeBytes(),
				"createdAt", entity.getCreatedAt().toString());
	}
}
