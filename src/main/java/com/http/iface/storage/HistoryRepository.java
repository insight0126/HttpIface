package com.http.iface.storage;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HistoryRepository extends JpaRepository<HistoryEntity, Long> {

	List<HistoryEntity> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
