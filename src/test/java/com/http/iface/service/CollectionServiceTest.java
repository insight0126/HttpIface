package com.http.iface.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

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

		RequestItemEntity saved = collectionService.saveRequest(collection.getId(), null, dto, null);
		assertNotNull(saved.getId());
		assertEquals("GET", saved.getMethod());

		RequestDto loaded = collectionService.readRequestDto(saved);
		assertEquals("https://example.com/users", loaded.getUrl());
		assertEquals(HttpMethod.GET, loaded.getMethod());
	}

	@Test
	void createFolderAndSaveRequestInside() {
		CollectionEntity collection = collectionService.createCollection("with-folder", "");
		var folder = collectionService.createFolder(collection.getId(), "登录");
		assertNotNull(folder.getId());

		RequestDto dto = new RequestDto();
		dto.setName("缺参");
		dto.setMethod(HttpMethod.POST);
		dto.setUrl("https://example.com/login");

		RequestItemEntity saved = collectionService.saveRequest(collection.getId(), null, dto, folder.getId());
		assertEquals(folder.getId(), saved.getFolderId());

		collectionService.deleteFolder(folder.getId());
		RequestItemEntity moved = collectionService.getRequest(saved.getId());
		assertNull(moved.getFolderId());
	}

	@Test
	void moveRequestAcrossCollections() {
		CollectionEntity source = collectionService.createCollection("src", "");
		CollectionEntity target = collectionService.createCollection("dst", "");
		var folder = collectionService.createFolder(target.getId(), "功能A");

		RequestDto dto = new RequestDto();
		dto.setName("case");
		dto.setMethod(HttpMethod.GET);
		dto.setUrl("https://example.com/case");
		RequestItemEntity saved = collectionService.saveRequest(source.getId(), null, dto, null);

		RequestItemEntity moved = collectionService.saveRequest(target.getId(), saved.getId(), dto, folder.getId());
		assertEquals(target.getId(), moved.getCollectionId());
		assertEquals(folder.getId(), moved.getFolderId());
	}
}
