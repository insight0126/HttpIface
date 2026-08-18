package com.http.iface.web.dto;

import java.util.List;
import java.util.Map;

import com.http.iface.domain.HttpResponseModel;

public class ResponseDto {

	private int statusCode;
	private String statusText;
	private Map<String, List<String>> headers;
	private String body;
	private String bodyFormatted;
	private long elapsedMs;
	private long sizeBytes;
	private boolean truncated;
	private String errorMessage;

	public static ResponseDto fromModel(HttpResponseModel model) {
		ResponseDto dto = new ResponseDto();
		dto.setStatusCode(model.statusCode());
		dto.setStatusText(model.statusText());
		dto.setHeaders(model.headers());
		dto.setBody(model.body());
		dto.setBodyFormatted(model.bodyPreview());
		dto.setElapsedMs(model.elapsedMs());
		dto.setSizeBytes(model.sizeBytes());
		dto.setTruncated(model.truncated());
		dto.setErrorMessage(model.errorMessage());
		return dto;
	}

	public int getStatusCode() {
		return statusCode;
	}

	public void setStatusCode(int statusCode) {
		this.statusCode = statusCode;
	}

	public String getStatusText() {
		return statusText;
	}

	public void setStatusText(String statusText) {
		this.statusText = statusText;
	}

	public Map<String, List<String>> getHeaders() {
		return headers;
	}

	public void setHeaders(Map<String, List<String>> headers) {
		this.headers = headers;
	}

	public String getBody() {
		return body;
	}

	public void setBody(String body) {
		this.body = body;
	}

	public String getBodyFormatted() {
		return bodyFormatted;
	}

	public void setBodyFormatted(String bodyFormatted) {
		this.bodyFormatted = bodyFormatted;
	}

	public long getElapsedMs() {
		return elapsedMs;
	}

	public void setElapsedMs(long elapsedMs) {
		this.elapsedMs = elapsedMs;
	}

	public long getSizeBytes() {
		return sizeBytes;
	}

	public void setSizeBytes(long sizeBytes) {
		this.sizeBytes = sizeBytes;
	}

	public boolean isTruncated() {
		return truncated;
	}

	public void setTruncated(boolean truncated) {
		this.truncated = truncated;
	}

	public String getErrorMessage() {
		return errorMessage;
	}

	public void setErrorMessage(String errorMessage) {
		this.errorMessage = errorMessage;
	}
}
