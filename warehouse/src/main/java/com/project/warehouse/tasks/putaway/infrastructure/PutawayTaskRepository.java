package com.project.warehouse.tasks.putaway.infrastructure;

import com.project.warehouse.tasks.putaway.domain.PutawayTask;
import com.project.warehouse.tasks.putaway.domain.PutawayTaskStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface PutawayTaskRepository extends JpaRepository<PutawayTask, Long> {
    boolean existsByTaskNo(String taskNo);
    Page<PutawayTask> findByStatus(PutawayTaskStatus status, Pageable pageable);
    List<PutawayTask> findByStockEntryIdAndStatusIn(Long stockEntryId, Collection<PutawayTaskStatus> statuses);
}