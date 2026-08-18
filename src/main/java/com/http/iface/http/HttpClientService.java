package com.http.iface.http;

import com.http.iface.domain.HttpRequestModel;
import com.http.iface.domain.HttpResponseModel;

/**
 * Abstraction over the concrete HTTP client implementation.
 */
public interface HttpClientService {

	HttpResponseModel execute(HttpRequestModel request);

}
