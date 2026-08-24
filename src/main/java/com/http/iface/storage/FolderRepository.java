package com.http.iface.storage;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface FolderRepository extends JpaRepository<FolderEntity, Long> {

	List<FolderEntity> findByCollectionIdOrderBySortOrderAscIdAsc(Long collectionId);

	void deleteByCollectionId(Long collectionId);

	long countByCollectionId(Long collectionId);
}
