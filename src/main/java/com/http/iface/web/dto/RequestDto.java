package com.http.iface.web.dto;

import java.util.List;

import com.http.iface.domain.BodyType;
import com.http.iface.domain.HttpMethod;
import com.http.iface.domain.HttpRequestModel;
import com.http.iface.domain.KeyValuePair;
import com.http.iface.domain.RequestBodyModel;

public class RequestDto {

	private String name;
	private HttpMethod method = HttpMethod.GET;
	private String url = "";
	private List<KeyValuePair> headers = List.of();
	private List<KeyValuePair> query = List.of();
	private BodyDto body = new BodyDto();

	public HttpRequestModel toModel() {
		RequestBodyModel bodyModel = body == null ? RequestBodyModel.none() : body.toModel();
		return new HttpRequestModel(name, method, url, headers, query, bodyModel);
	}

	public static RequestDto fromModel(HttpRequestModel model) {
		RequestDto dto = new RequestDto();
		dto.setName(model.name());
		dto.setMethod(model.method());
		dto.setUrl(model.url());
		dto.setHeaders(model.headers());
		dto.setQuery(model.query());
		dto.setBody(BodyDto.fromModel(model.body()));
		return dto;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public HttpMethod getMethod() {
		return method;
	}

	public void setMethod(HttpMethod method) {
		this.method = method;
	}

	public String getUrl() {
		return url;
	}

	public void setUrl(String url) {
		this.url = url;
	}

	public List<KeyValuePair> getHeaders() {
		return headers;
	}

	public void setHeaders(List<KeyValuePair> headers) {
		this.headers = headers;
	}

	public List<KeyValuePair> getQuery() {
		return query;
	}

	public void setQuery(List<KeyValuePair> query) {
		this.query = query;
	}

	public BodyDto getBody() {
		return body;
	}

	public void setBody(BodyDto body) {
		this.body = body;
	}

	public static class BodyDto {
		private BodyType type = BodyType.NONE;
		private String raw = "";
		private String rawLanguage = "json";
		private List<KeyValuePair> urlencoded = List.of();
		private List<KeyValuePair> formData = List.of();

		public RequestBodyModel toModel() {
			return new RequestBodyModel(type, raw, rawLanguage, urlencoded, formData);
		}

		public static BodyDto fromModel(RequestBodyModel model) {
			BodyDto dto = new BodyDto();
			dto.setType(model.type());
			dto.setRaw(model.raw());
			dto.setRawLanguage(model.rawLanguage());
			dto.setUrlencoded(model.urlencoded());
			dto.setFormData(model.formData());
			return dto;
		}

		public BodyType getType() {
			return type;
		}

		public void setType(BodyType type) {
			this.type = type;
		}

		public String getRaw() {
			return raw;
		}

		public void setRaw(String raw) {
			this.raw = raw;
		}

		public String getRawLanguage() {
			return rawLanguage;
		}

		public void setRawLanguage(String rawLanguage) {
			this.rawLanguage = rawLanguage;
		}

		public List<KeyValuePair> getUrlencoded() {
			return urlencoded;
		}

		public void setUrlencoded(List<KeyValuePair> urlencoded) {
			this.urlencoded = urlencoded;
		}

		public List<KeyValuePair> getFormData() {
			return formData;
		}

		public void setFormData(List<KeyValuePair> formData) {
			this.formData = formData;
		}
	}
}
