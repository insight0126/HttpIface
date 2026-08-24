package com.http.iface.storage;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RequestItemRepository extends JpaRepository<RequestItemEntity, Long> {

	List<RequestItemEntity> findByCollectionIdOrderBySortOrderAscIdAsc(Long collectionId);

	List<RequestItemEntity> findByFolderIdOrderBySortOrderAscIdAsc(Long folderId);

	void deleteByCollectionId(Long collectionId);

	long countByCollectionId(Long collectionId);
}
