package com.http.iface.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.http.iface.domain.HttpMethod;
import com.http.iface.storage.CollectionEntity;
import com.http.iface.storage.RequestItemEntity;
import com.http.iface.web.dto.RequestDto;

@SpringBootTest
@Transactional
class CollectionServiceTest {

	@Autowired
	private CollectionService collectionService;

	@Test
	void createCollectionAndSaveRequest() {
		CollectionEntity collection = collectionService.createCollection("demo", "desc");
		assertNotNull(collection.getId());

		RequestDto dto = new RequestDto();
		dto.setName("list users");
		dto.setMethod(HttpMethod.GET);
		dto.setUrl("https://example.com/users");

		RequestItemEntity saved = collectionService.saveRequest(collection.getId(), null, dto);
		assertNotNull(saved.getId());
		assertEquals("GET", saved.getMethod());

		RequestDto loaded = collectionService.readRequestDto(saved);
		assertEquals("https://example.com/users", loaded.getUrl());
		assertEquals(HttpMethod.GET, loaded.getMethod());
	}
}
