package com.http.iface.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import com.http.iface.domain.HttpRequestModel;
import com.http.iface.domain.HttpResponseModel;
import com.http.iface.http.HttpClientService;
import com.http.iface.storage.HistoryEntity;
import com.http.iface.storage.HistoryRepository;
import com.http.iface.web.dto.RequestDto;
import com.http.iface.web.dto.ResponseDto;

@Service
public class RequestExecutionService {

	private static final int HISTORY_BODY_MAX_CHARS = 200_000;

	private final HttpClientService httpClientService;
	private final HistoryRepository historyRepository;
	private final ObjectMapper objectMapper;
	private final int historyLimit;

	public RequestExecutionService(
			HttpClientService httpClientService,
			HistoryRepository historyRepository,
			ObjectMapper objectMapper,
			@Value("${http-iface.history-limit:100}") int historyLimit) {
		this.httpClientService = httpClientService;
		this.historyRepository = historyRepository;
		this.objectMapper = objectMapper;
		this.historyLimit = historyLimit;
	}

	public ResponseDto send(RequestDto dto, boolean saveHistory) {
		HttpRequestModel model = dto.toModel();
		HttpResponseModel response = httpClientService.execute(model);
		ResponseDto responseDto = ResponseDto.fromModel(response);
		if (saveHistory) {
			persistHistory(RequestDto.fromModel(model), capHistoryResponse(copyResponse(responseDto)));
		}
		return responseDto;
	}

	@Transactional(readOnly = true)
	public List<HistoryEntity> listHistory() {
		return historyRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(0, historyLimit));
	}

	@Transactional(readOnly = true)
	public HistoryEntity getHistory(Long id) {
		return historyRepository.findById(id)
				.orElseThrow(() -> new NotFoundException("历史记录不存在: " + id));
	}

	@Transactional
	public void clearHistory() {
		historyRepository.deleteAll();
	}

	public RequestDto readHistoryRequest(HistoryEntity entity) {
		try {
			return objectMapper.readValue(entity.getRequestJson(), RequestDto.class);
		}
		catch (JacksonException ex) {
			throw new IllegalStateException("历史请求 JSON 损坏: " + entity.getId(), ex);
		}
	}

	public ResponseDto readHistoryResponse(HistoryEntity entity) {
		try {
			return objectMapper.readValue(entity.getResponseJson(), ResponseDto.class);
		}
		catch (JacksonException ex) {
			throw new IllegalStateException("历史响应 JSON 损坏: " + entity.getId(), ex);
		}
	}

	private void persistHistory(RequestDto request, ResponseDto response) {
		HistoryEntity entity = new HistoryEntity();
		entity.setMethod(request.getMethod() == null ? "GET" : request.getMethod().name());
		entity.setUrl(request.getUrl() == null ? "" : request.getUrl());
		entity.setStatusCode(response.getStatusCode());
		entity.setElapsedMs(response.getElapsedMs());
		entity.setSizeBytes(response.getSizeBytes());
		entity.setRequestJson(writeJson(stripFilePayload(request)));
		entity.setResponseJson(writeJson(response));
		historyRepository.save(entity);
		trimHistory();
	}

	/**
	 * Avoid persisting large base64 file blobs into history JSON.
	 */
	static RequestDto stripFilePayload(RequestDto source) {
		RequestDto copy = RequestDto.fromModel(source.toModel());
		if (copy.getBody() != null && copy.getBody().getFormData() != null) {
			copy.getBody().setFormData(copy.getBody().getFormData().stream()
					.map(pair -> pair.isFile()
							? new com.http.iface.domain.KeyValuePair(
									pair.key(),
									pair.fileName() == null ? pair.value() : pair.fileName(),
									pair.enabled(),
									"file",
									pair.fileName(),
									null)
							: pair)
					.toList());
		}
		return copy;
	}

	private void trimHistory() {
		List<HistoryEntity> all = historyRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(0, historyLimit + 200));
		if (all.size() <= historyLimit) {
			return;
		}
		historyRepository.deleteAll(all.subList(historyLimit, all.size()));
	}

	static ResponseDto copyResponse(ResponseDto source) {
		ResponseDto copy = new ResponseDto();
		copy.setStatusCode(source.getStatusCode());
		copy.setStatusText(source.getStatusText());
		copy.setHeaders(source.getHeaders());
		copy.setBody(source.getBody());
		copy.setBodyFormatted(source.getBodyFormatted());
		copy.setElapsedMs(source.getElapsedMs());
		copy.setSizeBytes(source.getSizeBytes());
		copy.setTruncated(source.isTruncated());
		copy.setErrorMessage(source.getErrorMessage());
		return copy;
	}

	static ResponseDto capHistoryResponse(ResponseDto source) {
		if (source.getBody() != null && source.getBody().length() > HISTORY_BODY_MAX_CHARS) {
			source.setBody(source.getBody().substring(0, HISTORY_BODY_MAX_CHARS));
			source.setTruncated(true);
		}
		if (source.getBodyFormatted() != null && source.getBodyFormatted().length() > HISTORY_BODY_MAX_CHARS) {
			source.setBodyFormatted(source.getBodyFormatted().substring(0, HISTORY_BODY_MAX_CHARS));
		}
		return source;
	}

	private String writeJson(Object value) {
		try {
			return objectMapper.writeValueAsString(value);
		}
		catch (JacksonException ex) {
			throw new IllegalStateException("序列化失败", ex);
		}
	}
}
