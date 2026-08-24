package com.http.iface.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import com.http.iface.domain.HttpRequestModel;
import com.http.iface.storage.CollectionEntity;
import com.http.iface.storage.CollectionRepository;
import com.http.iface.storage.FolderEntity;
import com.http.iface.storage.FolderRepository;
import com.http.iface.storage.RequestItemEntity;
import com.http.iface.storage.RequestItemRepository;
import com.http.iface.web.dto.RequestDto;

@Service
public class CollectionService {

	private final CollectionRepository collectionRepository;
	private final FolderRepository folderRepository;
	private final RequestItemRepository requestItemRepository;
	private final ObjectMapper objectMapper;

	public CollectionService(
			CollectionRepository collectionRepository,
			FolderRepository folderRepository,
			RequestItemRepository requestItemRepository,
			ObjectMapper objectMapper) {
		this.collectionRepository = collectionRepository;
		this.folderRepository = folderRepository;
		this.requestItemRepository = requestItemRepository;
		this.objectMapper = objectMapper;
	}

	@Transactional(readOnly = true)
	public List<CollectionEntity> listCollections() {
		return collectionRepository.findAll();
	}

	@Transactional
	public CollectionEntity createCollection(String name, String description) {
		CollectionEntity entity = new CollectionEntity();
		entity.setName(requireName(name));
		entity.setDescription(description == null ? "" : description);
		return collectionRepository.save(entity);
	}

	@Transactional
	public CollectionEntity renameCollection(Long id, String name, String description) {
		CollectionEntity entity = requireCollection(id);
		if (name != null && !name.isBlank()) {
			entity.setName(name.trim());
		}
		if (description != null) {
			entity.setDescription(description);
		}
		return collectionRepository.save(entity);
	}

	@Transactional
	public void deleteCollection(Long id) {
		requireCollection(id);
		requestItemRepository.deleteByCollectionId(id);
		folderRepository.deleteByCollectionId(id);
		collectionRepository.deleteById(id);
	}

	@Transactional(readOnly = true)
	public List<FolderEntity> listFolders(Long collectionId) {
		requireCollection(collectionId);
		return folderRepository.findByCollectionIdOrderBySortOrderAscIdAsc(collectionId);
	}

	@Transactional
	public FolderEntity createFolder(Long collectionId, String name) {
		requireCollection(collectionId);
		FolderEntity entity = new FolderEntity();
		entity.setCollectionId(collectionId);
		entity.setName(requireName(name));
		entity.setSortOrder((int) folderRepository.countByCollectionId(collectionId));
		return folderRepository.save(entity);
	}

	@Transactional
	public FolderEntity renameFolder(Long folderId, String name) {
		FolderEntity entity = requireFolder(folderId);
		entity.setName(requireName(name));
		return folderRepository.save(entity);
	}

	@Transactional
	public void deleteFolder(Long folderId) {
		FolderEntity entity = requireFolder(folderId);
		for (RequestItemEntity request : requestItemRepository.findByFolderIdOrderBySortOrderAscIdAsc(folderId)) {
			request.setFolderId(null);
			requestItemRepository.save(request);
		}
		folderRepository.delete(entity);
	}

	@Transactional(readOnly = true)
	public FolderEntity getFolder(Long folderId) {
		return requireFolder(folderId);
	}

	@Transactional(readOnly = true)
	public List<RequestItemEntity> listRequests(Long collectionId) {
		requireCollection(collectionId);
		return requestItemRepository.findByCollectionIdOrderBySortOrderAscIdAsc(collectionId);
	}

	@Transactional(readOnly = true)
	public RequestItemEntity getRequest(Long requestId) {
		return requestItemRepository.findById(requestId)
				.orElseThrow(() -> new NotFoundException("请求不存在: " + requestId));
	}

	@Transactional
	public RequestItemEntity saveRequest(Long collectionId, Long requestId, RequestDto dto, Long folderId) {
		requireCollection(collectionId);
		Long resolvedFolderId = resolveFolderId(collectionId, folderId);
		HttpRequestModel model = dto.toModel();
		RequestItemEntity entity;
		if (requestId == null) {
			entity = new RequestItemEntity();
			entity.setCollectionId(collectionId);
			entity.setSortOrder((int) requestItemRepository.countByCollectionId(collectionId));
		}
		else {
			entity = getRequest(requestId);
			Long previousCollectionId = entity.getCollectionId();
			if (!previousCollectionId.equals(collectionId)) {
				// 允许拖拽跨集合移动
				entity.setCollectionId(collectionId);
				entity.setSortOrder((int) requestItemRepository.countByCollectionId(collectionId));
			}
		}
		String displayName = dto.getName() == null || dto.getName().isBlank()
				? model.method() + " " + model.url()
				: dto.getName().trim();
		entity.setName(displayName);
		entity.setMethod(model.method().name());
		entity.setUrl(model.url());
		entity.setFolderId(resolvedFolderId);
		entity.setRequestJson(writeJson(RequestDto.fromModel(model)));
		return requestItemRepository.save(entity);
	}

	@Transactional
	public void deleteRequest(Long requestId) {
		RequestItemEntity entity = getRequest(requestId);
		requestItemRepository.delete(entity);
	}

	public RequestDto readRequestDto(RequestItemEntity entity) {
		try {
			return objectMapper.readValue(entity.getRequestJson(), RequestDto.class);
		}
		catch (JacksonException ex) {
			throw new IllegalStateException("请求 JSON 损坏: " + entity.getId(), ex);
		}
	}

	public Map<String, Object> requestSummary(RequestItemEntity entity) {
		Map<String, Object> map = new HashMap<>();
		map.put("id", entity.getId());
		map.put("collectionId", entity.getCollectionId());
		map.put("folderId", entity.getFolderId());
		map.put("name", entity.getName());
		map.put("method", entity.getMethod());
		map.put("url", entity.getUrl());
		map.put("sortOrder", entity.getSortOrder());
		return map;
	}

	public Map<String, Object> folderSummary(FolderEntity entity) {
		Map<String, Object> map = new HashMap<>();
		map.put("id", entity.getId());
		map.put("collectionId", entity.getCollectionId());
		map.put("name", entity.getName());
		map.put("sortOrder", entity.getSortOrder());
		return map;
	}

	private Long resolveFolderId(Long collectionId, Long folderId) {
		if (folderId == null) {
			return null;
		}
		FolderEntity folder = requireFolder(folderId);
		if (!folder.getCollectionId().equals(collectionId)) {
			throw new IllegalArgumentException("文件夹不属于该集合");
		}
		return folderId;
	}

	@Transactional(readOnly = true)
	public CollectionEntity getCollection(Long id) {
		return requireCollection(id);
	}

	private CollectionEntity requireCollection(Long id) {
		return collectionRepository.findById(id)
				.orElseThrow(() -> new NotFoundException("集合不存在: " + id));
	}

	private FolderEntity requireFolder(Long id) {
		return folderRepository.findById(id)
				.orElseThrow(() -> new NotFoundException("文件夹不存在: " + id));
	}

	private static String requireName(String name) {
		if (name == null || name.isBlank()) {
			throw new IllegalArgumentException("名称不能为空");
		}
		return name.trim();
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
